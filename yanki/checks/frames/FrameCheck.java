package com.jarvis.ultra;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.json.JSONObject;

/** JVM harness: exercise production Bridge on generated frames, with no input or screen capture. */
public final class FrameCheck {
    private static void require(boolean ok) {
        if (!ok) throw new AssertionError("Unexpected frame, permission or quality state");
    }

    private static void quality() {
        for (int target : new int[]{30, 60, 90, 120}) {
            StreamQuality q = new StreamQuality();
            require(q.height() == 720 && q.rate(target) == target);
            for (int i = 0; i < 6; i++) q.sample(80, target);
            require(q.height() == 480 && q.rate(target) == 30);
            for (int i = 0; i < 120; i++) q.sample(2, target);
            require(q.height() == 1080);
            for (int level = 0; level < StreamQuality.HEIGHT.length; level++) {
                q.select(level);
                for (int i = 0; i < 10; i++) q.sample(150, target);
                require(q.height() == StreamQuality.HEIGHT[level] && q.rate(target) == target);
            }
        }
    }

    private static void verify(Bridge video, int height, int count) throws Exception {
        long[] nanos = new long[count];
        long bytes = 0, network=0;
        JSONObject compatible=video.frame("",height);
        byte[] old=Base64.getDecoder().decode(compatible.getString("jpeg"));
        require(!compatible.getBoolean("control") && !compatible.has("tag"));
        int width = height == 480 ? 854 : height * 16 / 9;
        int oldColor = -1;
        for (int i = -3; i < count; ++i) {
            long start = System.nanoTime();
            Picture frame=video.picture("",height);
            JSONObject response = frame.info;
            require(!response.has("error") && !response.getBoolean("control") && !response.has("restored"));
            require(!frame.unchanged && response.has("tag"));
            if(i==-3)require(Arrays.equals(old,Arrays.copyOfRange(frame.data,frame.offset,frame.offset+frame.length)));
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(frame.data,frame.offset,frame.length));
            long elapsed = System.nanoTime() - start;
            require(img != null && img.getHeight() == height && Math.abs(img.getWidth() - width) <= 1);
            int color = (img.getRGB(img.getWidth() / 2, img.getHeight() / 2) >> 16) & 255;
            require(oldColor < 0 || Math.abs(color - oldColor) > 90);
            oldColor = color;
            require(frame.length <= (height <= 720 ? 270000 : 2050000));
            if (i >= 0) {
                nanos[i] = elapsed;
                bytes += frame.length;
                network += frame.received;
            }
            img.flush();
        }
        int still=0;
        for(int i=0;i<12;i++){
            Picture frame=video.picture("",height);
            require(frame.unchanged && !frame.info.getBoolean("control"));
            require(frame.data==null && frame.length==0 && frame.received < 512);
            still+=frame.received;
        }
        Arrays.sort(nanos);
        double median = (nanos[(count - 1) / 2] + nanos[count / 2]) / 2.0;
        System.out.printf(Locale.ROOT,"%d,%d,%d,%d,%d,%.2f,%.2f%n", height,count,bytes/count,network/count,still/12,
                median / 1e6, nanos[(int)Math.ceil(count * .95) - 1] / 1e6);
    }

    public static void main(String[] args) throws Exception {
        quality();
        ImageIO.setUseCache(false);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        String code = in.readLine();
        require(code != null && code.startsWith("127.0.0.1/"));
        Bridge client = new Bridge(code);
        try {
            require(client.request("pair", "").has("key"));
            Bridge video = client.channel();
            try {
                require(video.picture("",720).info.has("error"));
                System.out.println("NO_FRAME_BEFORE_PERMISSION");
                require("ready".equals(in.readLine()));
                for (int h : new int[]{480,720,1080,1440,2160}) verify(video, h, 30);
                System.out.println("READY_TO_REVOKE");
                require("revoked".equals(in.readLine()));
                Picture ended = video.picture("",2160);
                require(ended.info.has("error") && ended.data==null && !ended.unchanged);
                System.out.println("NO_FRAME_AFTER_REVOCATION");
            } finally { video.close(); }
        } finally { client.close(); }
    }
}

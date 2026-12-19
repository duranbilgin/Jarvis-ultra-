package com.jarvis.ultra;

/** Full-height portrait layout. Only narrow, content-free divider bands expand. */
final class PanelViewport {
    private static final int[][] GUTTERS={
        {13,25,119,127,486,493,745,754,946,960}, // Açılış
        {31,35,113,125,541,552,687,697,882,898}, // Ana kontrol
        {53,61,393,411,852,881}, // Enerji çekirdeği
        {84,98,656,666,769,780,853,864}, // Sohbet
        {74,77,165,177,732,740,856,869},
        {74,80,340,355,846,867},
        {68,73,460,478,851,874},
        {128,130,179,185,510,515,617,624,779,783,884,894},
        {77,86,219,231,618,644,846,875},
        {83,91,173,181,442,458,636,646,795,837},
        {53,63,147,159,284,290,778,812,876,896},
        {75,82,297,313,758,770,842,865},
        {70,76,194,204,596,609,845,869},
        {84,90,127,136,449,455,681,690,847,866},
        {91,100,159,172,923,936,990,998}, // Yüzen küre panosu
        {184,201,388,401,574,585,773,791,915,945}, // Renk paleti
        {223,246,492,510,737,757,951,976}, // Alt navigasyon
        {109,129,225,238,367,378,481,493,606,615,727,750,901,926}
    };
    private final int[] source;
    private final float[] dest;
    private final float left, top, width, height, scale;

    PanelViewport(int page,int srcWidth,int srcHeight,int roomWidth,int roomHeight){
        int sw=Math.max(1,srcWidth),sh=Math.max(1,srcHeight);
        float cw=Math.max(0,roomWidth), ch=Math.max(0,roomHeight);
        scale=Math.min(cw/sw,ch/sh);
        width=sw*scale;
        left=(cw-width)*.5f;
        float baseHeight=sh*scale;
        boolean portrait=roomHeight>=roomWidth&&baseHeight>0&&width>=cw-1f;
        int[] points=page>=1&&page<=GUTTERS.length?GUTTERS[page-1]:new int[]{900,930};
        float expansion=portrait?Math.max(0,ch-baseHeight):0;
        height=baseHeight+expansion;top=(ch-height)*.5f;

        if(expansion<.7f){source=new int[]{0,sh};dest=new float[]{top,top+height};return;}
        source=new int[points.length+2];dest=new float[points.length+2];
        source[0]=0;dest[0]=top;
        float extraPerBand=expansion/(points.length/2);
        for(int i=0;i<points.length;i++){
            int mark=Math.round(sh*points[i]/1000f);
            source[i+1]=mark;
            dest[i+1]=top+mark*scale+extraPerBand*((i+1)/2);
        }
        source[source.length-1]=sh;dest[dest.length-1]=top+height;
    }
    float x(float fraction){return left+width*fraction/1000f;}
    float y(float fraction){
        if(fraction<=0)return top;if(fraction>=1000)return top+height;
        float raw=source[source.length-1]*fraction/1000f;
        int index=1;
        while(index<source.length-1&&raw>source[index])index++;
        int from=source[index-1],to=source[index];
        if(to<=from)return dest[index];
        return dest[index-1]+(raw-from)*(dest[index]-dest[index-1])/(to-from);
    }
    int count(){return source.length;}
    int source(int index){return source[index];}
    float dest(int index){return dest[index];}
    float scale(){return scale;}
    float width(){return width;}
    float height(){return height;}
}

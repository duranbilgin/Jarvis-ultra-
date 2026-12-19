package com.jarvis.ultra;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class PermissionQueueTest {
    @Test public void asksInOrderAndSkipsAlreadyGranted(){
        PermissionQueue q=new PermissionQueue(Arrays.asList(new String[]{"mic"},new String[]{"camera"},
            new String[]{"contacts","phone"},new String[]{"bluetooth"}));
        Set<String> given=new HashSet<>(Arrays.asList("mic","contacts"));
        assertArrayEquals(new String[]{"camera"},q.next(given::contains,p->false));
        assertArrayEquals(new String[]{"phone"},q.next(given::contains,p->false));
        given.add("bluetooth");
        assertNull(q.next(given::contains,p->false));
    }
    @Test public void deniedPermissionsAreNotPromptedAgain(){
        PermissionQueue q=new PermissionQueue(Arrays.asList(new String[]{"mic","phone"},new String[]{"camera"}));
        assertArrayEquals(new String[]{"mic"},q.next(p->false,p->p.equals("phone")));
        assertArrayEquals(new String[]{"camera"},q.next(p->false,p->false));
        assertNull(q.next(p->false,p->false));
    }
}

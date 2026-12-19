package com.jarvis.ultra;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Sequential permission prompts; a completed or blocked request is never looped. */
final class PermissionQueue {
    private final ArrayDeque<String[]> groups=new ArrayDeque<>();
    PermissionQueue(List<String[]> source){for(String[] group:source)groups.add(group.clone());}
    String[] next(Predicate<String> granted,Predicate<String> unavailable){
        while(!groups.isEmpty()){
            String[] candidate=groups.removeFirst();
            ArrayList<String> missing=new ArrayList<>();
            for(String permission:candidate)
                if(!granted.test(permission)&&!unavailable.test(permission))missing.add(permission);
            if(!missing.isEmpty())return missing.toArray(new String[0]);
        }
        return null;
    }
}

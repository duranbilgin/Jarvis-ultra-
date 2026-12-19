package com.jarvis.ultra;

/** The same five tab destinations are used on artwork, native details and the command hub. */
final class ReferenceNavigation {
    private static final String[] ACTIONS={"page:2","page:4","page:3","page:5","native:menu"};
    private ReferenceNavigation(){}
    static String action(int tab){return ACTIONS[tab];}
}

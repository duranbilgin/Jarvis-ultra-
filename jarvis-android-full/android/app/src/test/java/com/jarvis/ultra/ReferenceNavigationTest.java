package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ReferenceNavigationTest {
    @Test public void fiveTabsResolveToSameReferenceDestinations() {
        String[] expected={"page:2","page:4","page:3","page:5","native:menu"};
        for(int i=0;i<expected.length;i++) assertEquals(expected[i],ReferenceNavigation.action(i));
    }
}

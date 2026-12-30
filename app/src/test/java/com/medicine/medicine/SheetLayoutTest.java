package com.medicine.medicine;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SheetLayoutTest {
    @Test
    public void closesByWhereTheFlickIsGoing() {
        assertFalse("small slow pull", SheetLayout.isClosing(100, 0, 1000));
        assertTrue("pulled over a third, then held", SheetLayout.isClosing(400, 0, 1000));
        assertTrue("short quick flick down", SheetLayout.isClosing(100, 1500, 1000));
        assertFalse("flicked back up", SheetLayout.isClosing(600, -1500, 1000));
        assertFalse("not pulled down at all", SheetLayout.isClosing(0, 5000, 1000));
    }
}

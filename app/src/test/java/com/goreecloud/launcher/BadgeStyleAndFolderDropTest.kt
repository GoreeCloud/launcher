package com.goreecloud.launcher
import org.junit.Assert.*
import org.junit.Test
class BadgeStyleAndFolderDropTest{
    @Test fun stylesPreserveConsent(){
        assertEquals(BadgeStyle.COUNT,BadgeStyle.resolve(true,null))
        assertEquals(BadgeStyle.DOT,BadgeStyle.resolve(true,"dot"))
        assertEquals(BadgeStyle.OFF,BadgeStyle.resolve(false,"count"))
        assertFalse(BadgeStyle.OFF.visible(4));assertFalse(BadgeStyle.DOT.visible(0));assertTrue(BadgeStyle.COUNT.visible(1))
    }
    @Test fun deliberateHoverOnly(){
        val gate=FolderDropGate();val target=FolderDropGate.Target(0,1,"b/B",FolderDropGate.Kind.APP)
        gate.begin("a/A");assertFalse(gate.observe(target,true,100));assertNull(gate.release(target,true,649))
        gate.begin("a/A");gate.observe(target,true,100);assertNotNull(gate.release(target,true,650))
        gate.begin("a/A");gate.observe(target,true,100);gate.observe(null,false,400);assertNull(gate.release(target,true,900))
    }
    @Test fun excludesSelfAndCrossProfile(){
        val gate=FolderDropGate();val target=FolderDropGate.Target(0,1,"a/A",FolderDropGate.Kind.APP)
        gate.begin("a/A");gate.observe(target,true,0);assertNull(gate.release(target,true,600))
        gate.begin("profile:7:b/B");gate.observe(target,true,0);assertNull(gate.release(target,true,600))
    }
}

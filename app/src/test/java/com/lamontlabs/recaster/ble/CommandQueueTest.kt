package com.lamontlabs.recaster.ble
import org.junit.Assert.*
import org.junit.Test
class CommandQueueTest {
 @Test fun serialized(){val q=CommandQueue();assertTrue(q.offer(listOf(byteArrayOf(1),byteArrayOf(2))));assertArrayEquals(byteArrayOf(1),q.next());assertNull(q.next());q.complete();assertArrayEquals(byteArrayOf(2),q.next())}
 @Test fun bounded(){val q=CommandQueue(1);assertFalse(q.offer(listOf(byteArrayOf(1),byteArrayOf(2))));assertNull(q.next())}
 @Test fun copies(){val q=CommandQueue();val b=byteArrayOf(1);q.offer(listOf(b));b[0]=2;assertArrayEquals(byteArrayOf(1),q.next())}
 @Test fun cleanup(){val q=CommandQueue();q.offer(listOf(byteArrayOf(1),byteArrayOf(2)));q.next();q.clear();assertFalse(q.active);assertNull(q.next())}
 @Test fun invalid(){assertFalse(CommandQueue().offer(listOf(byteArrayOf())))}
}

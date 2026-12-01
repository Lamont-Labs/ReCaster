package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class LightingGatewayTest{
 @Test fun valid(){assertEquals("light.room",LightingGateway("https://home.example:8123","light.room").entity)}
 @Test(expected=IllegalArgumentException::class) fun cleartext(){LightingGateway("http://home.example","light.room")}
 @Test(expected=IllegalArgumentException::class) fun credentials(){LightingGateway("https://user@home.example","light.room")}
 @Test(expected=IllegalArgumentException::class) fun path(){LightingGateway("https://home.example/api","light.room")}
 @Test(expected=IllegalArgumentException::class) fun otherDevice(){LightingGateway("https://home.example","lock.door")}
}

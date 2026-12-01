package com.lamontlabs.recaster.ble
enum class WandPlayer { ONE, TWO }
class PlayerWands(private val receive:(WandPlayer,WandEvent)->Unit){
 private val assignments=mutableMapOf<WandPlayer,String>()
 fun assign(player:WandPlayer,device:DiscoveredDevice):Boolean{
  if(device.kind!=DeviceKind.WAND||device.address.isBlank()||assignments.any{it.key!=player&&it.value.equals(device.address,true)})return false
  assignments[player]=device.address
  return true
 }
 fun address(player:WandPlayer)=assignments[player]
 fun remove(player:WandPlayer){assignments.remove(player)}
 fun route(player:WandPlayer,event:WandEvent){if(player in assignments)receive(player,event)}
}

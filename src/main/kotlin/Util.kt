package net.leloubil

context(param: T)
fun <T> implicit(): T = param


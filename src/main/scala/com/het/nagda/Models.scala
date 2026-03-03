package com.het.nagda

case class TokenData(token: String, tokenId: Int, frequency: Int, embeddedVector: Array[Double])
case class WindowedData(input: Array[TokenData], target: TokenData)
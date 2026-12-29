package com.example.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AdsbApiService {

    @GET("https://opendata.adsb.fi/api/v3/lat/{lat}/lon/{lon}/dist/{dist}")
    suspend fun fetchAdsbFi(
        @Path("lat") lat: String,
        @Path("lon") lon: String,
        @Path("dist") distNm: Int
    ): Response<ResponseBody>

    @GET("https://api.adsb.lol/v2/lat/{lat}/lon/{lon}/dist/{dist}")
    suspend fun fetchAdsbLol(
        @Path("lat") lat: String,
        @Path("lon") lon: String,
        @Path("dist") distNm: Int
    ): Response<ResponseBody>

    @GET("https://opensky-network.org/api/states/all")
    suspend fun fetchOpenSky(
        @Query("lamin") minLat: String,
        @Query("lomin") minLon: String,
        @Query("lamax") maxLat: String,
        @Query("lomax") maxLon: String
    ): Response<ResponseBody>
}

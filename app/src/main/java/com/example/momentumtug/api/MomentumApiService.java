package com.example.momentumtug.api;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface MomentumApiService {
    @POST("valida-dispositivo")
    Call<ValidationResponse> validateDevice(@Body ValidationRequest request);

    @POST("upload-sessao")
    Call<UploadResponse> uploadSessionData(@Body UploadSessionRequest request);
}

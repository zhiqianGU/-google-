package gu.project.navigator.response;



import com.fasterxml.jackson.annotation.*;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeoResponse(
        @JsonProperty("status")   String status,
        @JsonProperty("count")    String count,
        @JsonProperty("geocodes") List<Geocode> geocodes,
        @JsonProperty("infocode") String infocode,
        @JsonProperty("info")     String info
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Geocode(
            @JsonProperty("formatted_address")
            String formattedAddress,               // ← 新增这一行

            @JsonProperty("country")  String country,
            @JsonProperty("province") String province,
            @JsonProperty("citycode") String citycode,
            @JsonProperty("city")     String city,
            @JsonProperty("district") String district,

            @JsonProperty("street")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> street,

            @JsonProperty("number")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> number,

            @JsonProperty("location") String location,
            @JsonProperty("adcode")   String adcode,
            @JsonProperty("level")    String level
    ) {}
}


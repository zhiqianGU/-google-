package gu.project.navigator.response;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UnifiedRouteResponse(
        @JsonProperty("status")   String status,
        @JsonProperty("info")     String info,
        @JsonProperty("infocode") String infocode,
        @JsonProperty("count")    String count,
        @JsonProperty("route")    Route route
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record Route(
            // 两者共有
            @JsonProperty("origin")      String origin,
            @JsonProperty("destination") String destination,

            // 仅公交常见
            @JsonProperty("distance")   String distance,   // 起终点直线/步行距离（公交返回里有）
            @JsonProperty("taxi_cost")  String taxiCost,

            // 步行专用
            @JsonProperty("paths")      List<WalkPath> paths,

            // 公交专用
            @JsonProperty("transits")   List<Transit> transits
    ) {
        public boolean hasPaths()   { return paths   != null && !paths.isEmpty(); }
        public boolean hasTransits(){ return transits!= null && !transits.isEmpty(); }
    }

    /* ===================== 步行规划结构 ===================== */

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record WalkPath(
            @JsonProperty("distance") String distance,
            @JsonProperty("duration") String duration,
            @JsonProperty("steps")    List<WalkStep> steps,
            @JsonProperty("polyline") String polyline
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record WalkStep(
            @JsonProperty("instruction") String instruction,

            @JsonProperty("orientation")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> orientation,               // ← 允许 "东" 或 ["东"] 或 []

            @JsonProperty("road")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> road,                      // ← 允许 "某路" 或 ["某路"] 或 []

            @JsonProperty("distance")    String distance,
            @JsonProperty("duration")    String duration,
            @JsonProperty("polyline")    String polyline,

            @JsonProperty("action")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> action,                    // ← 允许 "直行" 或 ["直行"] 或 []

            @JsonProperty("assistant_action")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> assistantAction,           // ← 允许 "到达目的地" 或 ["到达目的地"] 或 []

            @JsonProperty("walk_type")   String walkType        // 仅步行：0 普通、1 人行横道、…（字符串保守处理）
    ) {}

    /* ===================== 公交换乘结构 ===================== */

    /** 单个换乘方案 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record Transit(
            @JsonProperty("cost")             String cost,
            @JsonProperty("duration")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> duration,
            @JsonProperty("nightflag")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> nightFlag,
            @JsonProperty("walking_distance")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> walkingDistance,
            @JsonProperty("segments")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<Segment> segments,
            @JsonProperty("polyline")         String polyline
    ) {}

    /** 换乘路段 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record Segment(
            // walking 见第3点
            @JsonProperty("walking")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<Walking> walking,

            @JsonProperty("bus") Bus bus,

            @JsonProperty("entrance")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<Entrance> entrance,

            @JsonProperty("exit")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<Exit> exit,

            @JsonProperty("railway")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<Railway> railway
    ) {}

    /** 公交换乘中的步行（注意不是上面的 WalkPath/WalkStep 结构） */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record Walking(
            @JsonProperty("origin")      String origin,
            @JsonProperty("destination") String destination,
            @JsonProperty("distance")    String distance,
            @JsonProperty("duration")    String duration,
            @JsonProperty("steps")       List<WalkSubStep> steps,
            @JsonProperty("polyline")    String polyline
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record WalkSubStep(
            @JsonProperty("instruction") String instruction,

            @JsonProperty("road")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> road,

            @JsonProperty("distance")    String distance,
            @JsonProperty("duration")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> duration,
            @JsonProperty("polyline")    String polyline,

            @JsonProperty("action")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> action,

            @JsonProperty("assistant_action")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> assistantAction
    ) {}

    /** 公交方案信息 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record Bus(
            @JsonProperty("buslines") List<BusLine> busLines
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record BusLine(
            @JsonProperty("departure_stop") Stop departureStop,
            @JsonProperty("arrival_stop")   Stop arrivalStop,
            @JsonProperty("name")           String name,
            @JsonProperty("id")             String id,
            @JsonProperty("type")           String type,
            @JsonProperty("distance")       String distance,
            @JsonProperty("duration")       String duration,
            @JsonProperty("polyline")       String polyline,  // 116.481247,39.990704;116.481270,39.990726;...
            @JsonProperty("start_time")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> startTime,

            @JsonProperty("end_time")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<String> endTime,
            @JsonProperty("via_num")        String viaNum,
            @JsonProperty("via_stops")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<ViaStop> viaStops
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record Stop(
            @JsonProperty("name")     String name,
            @JsonProperty("id")       String id,
            @JsonProperty("location") String location
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record ViaStop(
            @JsonProperty("name")     String name,
            @JsonProperty("id")       String id,
            @JsonProperty("location") String location
    ) {}

    /** 地铁出入口（地铁路段才有） */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record Entrance(
            @JsonProperty("name")     String name,
            @JsonProperty("location") String location
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record Exit(
            @JsonProperty("name")     String name,
            @JsonProperty("location") String location
    ) {}

    /** 火车换乘信息（extensions=all 时可能返回更多） */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Railway(
            @JsonProperty("id")              String id,
            @JsonProperty("time")            String time,
            @JsonProperty("name")            String name,
            @JsonProperty("trip")            String trip,
            @JsonProperty("distance")        String distance,
            @JsonProperty("type")            String type,   // 2010 普客、2011 高铁 G、… 用字符串保守处理
            @JsonProperty("departure_stop")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<RailwayStop> departureStop,
            @JsonProperty("arrival_stop")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<RailwayStop> arrivalStop,
            @JsonProperty("via_stop")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<ViaRailwayStop> viaStop,
            @JsonProperty("alters")
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<AlterScheme> alters
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record RailwayStop(
            @JsonProperty("id")       String id,
            @JsonProperty("name")     String name,
            @JsonProperty("location") String location,
            @JsonProperty("adcode")   String adcode,
            @JsonProperty("time")     String time,
            @JsonProperty("start")    String start, // 1/0
            @JsonProperty("end")      String end    // 1/0
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record ViaRailwayStop(
            @JsonProperty("name")     String name,
            @JsonProperty("id")       String id,
            @JsonProperty("location") String location,
            @JsonProperty("time")     String time,
            @JsonProperty("wait")     String waitTime
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record AlterScheme(
            @JsonProperty("id")     String id,
            @JsonProperty("name")   String name,
            @JsonProperty("spaces") List<SeatSpace> spaces
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public  record SeatSpace(
            @JsonProperty("code") String code, // 仓位编码
            @JsonProperty("cost") String cost  // 费用
    ) {}
}

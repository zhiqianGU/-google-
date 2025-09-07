//package gu.project.navigator.mapper;
//
//import gu.project.navigator.model.UserRoute;
//import org.apache.ibatis.annotations.Mapper;
//import org.apache.ibatis.annotations.Param;
//
//@Mapper
//public interface UserRouteMapper {
//    int insert(UserRoute r);
//    List<UserRoute> findRecent(@Param("userId") Long userId,
//                               @Param("limit") int limit,
//                               @Param("offset") int offset);
//    int updateNote(@Param("id") Long id, @Param("userId") Long userId, @Param("note") String note);
//    int toggleFavorite(@Param("id") Long id, @Param("userId") Long userId, @Param("favorite") boolean favorite);
//    int delete(@Param("id") Long id, @Param("userId") Long userId);
//}

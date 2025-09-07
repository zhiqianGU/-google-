package gu.project.navigator.mapper;

import gu.project.navigator.model.UserList;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface UserListMapper {
    void insert(UserList list);

    List<UserList> findByUserId(Long userId);

    UserList findById(Long listId);

    int delete(@Param("id") Long id);

    int update(@Param("id") Long id,
               @Param("listname") String listname,
               @Param("note") String note);
}

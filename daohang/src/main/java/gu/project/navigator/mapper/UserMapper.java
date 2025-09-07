package gu.project.navigator.mapper;

import gu.project.navigator.model.User;

import org.apache.ibatis.annotations.Param;

public interface UserMapper {
    int insert(User user);

    User findByLogin(@Param("login") String login);

    User findById(@Param("id") Long id);

}
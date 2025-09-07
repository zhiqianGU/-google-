package gu.project.navigator.mapper;

import gu.project.navigator.model.ListItem;
import org.apache.ibatis.annotations.Param;

public interface ListItemMapper {
    void insert(ListItem item);

    void deleteById(Long itemId);

    int deleteByListId(@Param("listId") Long listId);

    ListItem findById(Long itemId);

    int updateNote(@Param("id") Long id,
                   @Param("note") String note);
}

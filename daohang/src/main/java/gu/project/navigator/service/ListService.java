package gu.project.navigator.service;

import gu.project.navigator.dto.PlaceDto;
import gu.project.navigator.exception.ErrorCode;
import gu.project.navigator.exception.NavigatorException;
import gu.project.navigator.mapper.ListItemMapper;
import gu.project.navigator.mapper.PlaceMapper;
import gu.project.navigator.mapper.UserListMapper;
import gu.project.navigator.model.ListItem;
import gu.project.navigator.model.Place;
import gu.project.navigator.model.UserList;
import gu.project.navigator.response.GeoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ListService {
    private final UserListMapper listMapper;
    private final PlaceMapper placeMapper;
    private final ListItemMapper itemMapper;
    private final MapService mapService;

    public ListService(UserListMapper listMapper, PlaceMapper placeMapper, ListItemMapper itemMapper, MapService mapService){
        this.listMapper = listMapper;
        this.placeMapper = placeMapper;
        this.itemMapper = itemMapper;
        this.mapService = mapService;
    }

    @Caching(evict = {
            @CacheEvict(cacheNames="user_lists", key="#userId + ':*'", allEntries=true)
    })
    public UserList createList(Long userId, String listname,String Note) {
        UserList list = new UserList();
        list.setUserId(userId);
        list.setListname(listname);
        list.setNote(Note);
        list.setState(true);            // 或者你想的默认枚举值
        list.setPublic(false);
        list.setCreated_at(LocalDateTime.now());
        list.setUpdated_at(LocalDateTime.now());
        listMapper.insert(list);
        return list;
    }

    @Cacheable(cacheNames = "user_lists",
            key = "#userId + ':p:' + #page + ':s:' + #size",
            unless = "#result == null || #result.isEmpty()")
    public List<UserList> allLists(Long userId) {
        return listMapper.findByUserId(userId);
    }


    @Caching(evict = {
            @CacheEvict(cacheNames="user_lists", key="#userId + ':*'", allEntries=true),
            @CacheEvict(cacheNames="list_items", key="#userId + ':' + #listId + ':*'", allEntries=true)
    })
    public void addPlaceToListByAddress(
            Long userId,
            Long listId,
            String address,
            int selectedIndex,
            String note
    ) throws IOException, InterruptedException {
        // 0. 校验列表属于当前用户
        UserList ul = listMapper.findById(listId);
        if (ul == null || !ul.getUserId().equals(userId)) {
            throw new NavigatorException(ErrorCode.NOT_FOUND);
        }

        // 1. 调用高德 geocode
        GeoResponse resp = mapService.geocode(address);
        List<GeoResponse.Geocode> codes = resp.geocodes();
        if (codes == null || selectedIndex >= codes.size()) {
            throw new NavigatorException(
                    ErrorCode.PARAM_ERROR,
                    "selectedIndex 超出范围，响应项数=" + (codes==null?0:codes.size())
            );
        }
        GeoResponse.Geocode g = codes.get(selectedIndex);

        // 2. 把选中条目转成 PlaceDto
        String[] parts = g.location().split(",");
        BigDecimal lng = new BigDecimal(parts[0]);
        BigDecimal lat = new BigDecimal(parts[1]);

// 把 List<String> 转成单一字符串
        String street = g.street() == null
                ? ""
                : String.join("", g.street());
        String number = g.number() == null
                ? ""
                : String.join("", g.number());
// 组合名称
        String name = street + number;
// 构造 DTO
        PlaceDto dto = new PlaceDto(
                g.location(),   // poiId
                name,           // name
                lat,
                lng,
                address,
                note
        );
        // 3. 调用原有逻辑入库
        addPlaceToList(listId, dto);
    }
    @Caching(evict = {
            @CacheEvict(cacheNames="user_lists", key="#userId + ':*'", allEntries=true),
            @CacheEvict(cacheNames="list_items", key="#userId + ':' + #listId + ':*'", allEntries=true)
    })
    public void addPlaceToList(Long listId, PlaceDto dto) {
        // 1. place 表里先查 poiId
        Place p = placeMapper.findByPoiId(dto.poiId());
        if (p == null) {
            p = new Place();
            p.setPoiId(dto.poiId());
            p.setName(dto.name());
            p.setLatitude(dto.latitude());
            p.setLongitude(dto.longitude());
            p.setAddress(dto.address());
            placeMapper.insert(p);
        }
        // 2. 再把 place.id 加进 list_item
        ListItem item = new ListItem();
        item.setListId(listId);
        item.setPlaceId(p.getId());
        item.setNote(dto.note());
        try {
            itemMapper.insert(item);
        } catch (DuplicateKeyException ex) {
            // 转成业务异常：已经添加过了
            throw new NavigatorException(
                    ErrorCode.LIST_ITEM_EXISTS,
                    "该地点已在列表中，无需重复添加"
            );
    }}

    @Cacheable(cacheNames = "list_items",
            key = "#userId + ':' + #listId + ':p:' + #page + ':s:' + #size",
            unless = "#result == null || #result.isEmpty()")
    public List<Place> listItems(Long listId) {
        return placeMapper.findByListId(listId);
    }



    @Caching(evict = {
            @CacheEvict(cacheNames="list_items", key="#userId + ':' + #listId + ':*'", allEntries=true),
            @CacheEvict(cacheNames="user_lists", key="#userId + ':*'", allEntries=true)
    })
    public void deleteList(Long userId, Long listId) {
        UserList ul = listMapper.findById(listId);
        if (ul == null || !ul.getUserId().equals(userId)) {
            throw new NavigatorException(ErrorCode.NOT_FOUND, "列表不存在或无权限");
        }
        // 先删条目，再删列表
        itemMapper.deleteByListId(listId);
        listMapper.delete(listId);
    }

    /**
     * 删除列表中的单个条目
     */
    @Caching(evict = {
            @CacheEvict(cacheNames="list_items", key="#userId + ':' + #listId + ':*'", allEntries=true)
    })
    public void deleteItem(Long userId, Long listId, Long itemId) {
        UserList ul = listMapper.findById(listId);
        if (ul == null || !ul.getUserId().equals(userId)) {
            throw new NavigatorException(ErrorCode.NOT_FOUND, "列表不存在或无权限");
        }
        ListItem item = itemMapper.findById(itemId);
        if (item == null || !item.getListId().equals(listId)) {
            throw new NavigatorException(ErrorCode.NOT_FOUND, "条目不存在或不属于该列表");
        }
        itemMapper.deleteById(itemId);
    }

    public void updateList(Long userId, Long listId, String listname, String note) {
        UserList ul = listMapper.findById(listId);
        if (ul == null || !ul.getUserId().equals(userId)) {
            throw new NavigatorException(ErrorCode.NOT_FOUND, "列表不存在或无权限");
        }
        listMapper.update(listId, listname, note);
    }

    /** 更新条目备注 */
    public void updateItemNote(Long userId, Long listId, Long itemId, String note) {
        UserList ul = listMapper.findById(listId);
        if (ul == null || !ul.getUserId().equals(userId)) {
            throw new NavigatorException(ErrorCode.NOT_FOUND, "列表不存在或无权限");
        }
        ListItem item = itemMapper.findById(itemId);
        if (item == null || !item.getListId().equals(listId)) {
            throw new NavigatorException(ErrorCode.NOT_FOUND, "条目不存在或不属于该列表");
        }
        itemMapper.updateNote(itemId, note);
    }
}

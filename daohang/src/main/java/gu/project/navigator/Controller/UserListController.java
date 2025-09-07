package gu.project.navigator.Controller;

import gu.project.navigator.exception.NavigatorException;
import gu.project.navigator.model.Place;
import gu.project.navigator.model.UserList;
import gu.project.navigator.req.AddPlaceByAddressReq;
import gu.project.navigator.req.AddPlaceReq;
import gu.project.navigator.req.CreateListReq;
import gu.project.navigator.req.UpdateItemNoteReq;
import gu.project.navigator.service.ListService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/user/lists")
public class UserListController {

    private final ListService listService;

    public UserListController(ListService listService) {
        this.listService = listService;
    }

    // 获取当前用户的所有列表
    @GetMapping
    public List<UserList> getLists(@AuthenticationPrincipal Long userId) {
   // 从 username 拿到 userId，或把 userId 放在 Authentication 里
        return listService.allLists(userId);
    }

    // 创建新列表
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserList createList(@AuthenticationPrincipal Long userId,
                               @RequestBody @Valid CreateListReq req) {
        return listService.createList(userId, req.listname(), req.note());
    }

    // 向列表添加地点
    @PostMapping("/{listId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public void addItem(@PathVariable Long listId,
                        @RequestBody @Valid AddPlaceReq req) {
        listService.addPlaceToList(listId, req.toDto());
    }

    // 列出列表中的地点
    @GetMapping("/{listId}/items")
    public List<Place> getItems(@PathVariable Long listId) {
        return listService.listItems(listId);
    }

    @PostMapping("/{listId}/items/by-address")
    @ResponseStatus(HttpStatus.CREATED)
    public void addItemByAddress(
            @PathVariable Long listId,
            @AuthenticationPrincipal Long userId,
            @RequestBody @Valid AddPlaceByAddressReq req
    ) throws IOException, InterruptedException {
        listService.addPlaceToListByAddress(
                userId,
                listId,
                req.address(),
                req.selectedIndex(),
                req.note()
        );
    }

    @DeleteMapping("/{listId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteList(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long listId
    ) {
        listService.deleteList(userId, listId);
    }

    /**
     * 删除列表中的单个条目
     */
    @DeleteMapping("/{listId}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long listId,
            @PathVariable Long itemId
    ) {
        listService.deleteItem(userId, listId, itemId);
    }
    // 删除地点 / 列表等
    @PutMapping("/{listId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateList(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long listId,
            @RequestBody @Valid CreateListReq req
    ) {
        listService.updateList(userId, listId, req.listname(), req.note());
    }

    /** 更新条目备注 */
    @PatchMapping("/{listId}/items/{itemId}/note")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateItemNote(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long listId,
            @PathVariable Long itemId,
            @RequestBody @Valid UpdateItemNoteReq req
    ) {
        listService.updateItemNote(userId, listId, itemId, req.note());
    }
}

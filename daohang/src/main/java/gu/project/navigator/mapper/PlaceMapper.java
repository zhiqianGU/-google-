package gu.project.navigator.mapper;

import gu.project.navigator.model.Place;

import java.util.List;

public interface PlaceMapper {
    void insert(Place p);

    List<Place> findByListId(Long listId);

    Place findByPoiId(String poiId);
}

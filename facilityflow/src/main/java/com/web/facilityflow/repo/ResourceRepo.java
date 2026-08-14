package com.web.facilityflow.repo;

import com.web.facilityflow.model.Resource;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.util.List;

public interface ResourceRepo extends MongoRepository<Resource, String> {

    @Query("{ 'type': { $regex: ?0, $options: 'i' }, 'capacity': { $gte: ?1 }, 'location': { $regex: ?2, $options: 'i' } }")
    List<Resource> findByFilters(String type, int capacity, String location);

    List<Resource> findByStatus(Resource.Status status);

    // For optional filters: if a parameter is null, we use wildcards
    default List<Resource> findWithOptionalFilters(String type, Integer capacity, String location) {
        String typeVal = (type != null && !type.isEmpty()) ? type : ".*";
        int capVal = (capacity != null) ? capacity : 0;
        String locVal = (location != null && !location.isEmpty()) ? location : ".*";
        return findByFilters(typeVal, capVal, locVal);
    }
}

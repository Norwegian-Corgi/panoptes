package com.norwegiancorgi.panoptes.event;

import com.norwegiancorgi.panoptes.event.exception.EventNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class EventService {

    private final EventRepository repository;
    private final MongoTemplate mongoTemplate;

    public EventService(EventRepository repository, MongoTemplate mongoTemplate) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
    }

    public List<Event> findEvents(String agentId, EventStatus status, Instant since, int limit) {
        int effectiveLimit = Math.min(Math.max(limit, 1), 1000);
        Query query = new Query();
        if (agentId != null) {
            query.addCriteria(Criteria.where("agentId").is(agentId));
        }
        if (status != null) {
            query.addCriteria(Criteria.where("status").is(status));
        }
        if (since != null) {
            query.addCriteria(Criteria.where("createdAt").gte(since));
        }
        query.with(Sort.by(Sort.Direction.DESC, "createdAt"));
        query.limit(effectiveLimit);
        return mongoTemplate.find(query, Event.class);
    }

    public Event findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new EventNotFoundException(id));
    }
}

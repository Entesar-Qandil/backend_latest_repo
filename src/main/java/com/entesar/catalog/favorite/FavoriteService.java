package com.entesar.catalog.favorite;

import com.entesar.catalog.favorite.dto.FavoriteResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FavoriteService {
    private final FavoriteRepository repo;

    public FavoriteService(FavoriteRepository repo) {
        this.repo = repo;
    }

    public FavoriteResponse map(Favorite f) {
        return new FavoriteResponse(f.getId(), f.getCatId(), f.getUserId(), f.getCreatedAt());
    }

    public List<FavoriteResponse> list(Long userId) {
        return repo.findByUserId(userId).stream().map(this::map).toList();
    }

    public FavoriteResponse create(Long userId, String catId) {
        if (catId == null || catId.isBlank()) throw new IllegalArgumentException("catId");
        if (repo.existsByUserIdAndCatId(userId, catId)) {
            // رجّع الموجود بدل ما ترمي خطأ
            return repo.findByUserId(userId).stream().filter(x -> x.getCatId().equals(catId))
                    .findFirst().map(this::map).orElseThrow();
        }
        Favorite f = new Favorite();
        f.setUserId(userId);
        f.setCatId(catId);
        return map(repo.save(f));
    }

    public FavoriteResponse update(Long id, String catId, Long userId) {
        Favorite f = repo.findById(id).orElseThrow();
        if (!f.getUserId().equals(userId)) throw new SecurityException("forbidden");
        if (catId != null && !catId.isBlank()) f.setCatId(catId);
        return map(repo.save(f));
    }

    public void delete(Long id, Long userId) {
        Favorite f = repo.findById(id).orElseThrow();
        if (!f.getUserId().equals(userId)) throw new SecurityException("forbidden");
        repo.deleteById(id);
    }
}

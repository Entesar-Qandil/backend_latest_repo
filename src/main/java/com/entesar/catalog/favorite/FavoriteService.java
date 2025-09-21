package com.entesar.catalog.favorite;

import com.entesar.catalog.favorite.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class FavoriteService {
    private final FavoriteRepository repo;
    public FavoriteService(FavoriteRepository repo){ this.repo = repo; }

    public FavoriteResponse create(CreateFavoriteRequest r){
        if (r.catId()==null || r.catId().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "catId is required");
        var exists = repo.findByUserIdAndCatId(r.userId(), r.catId()).isPresent();
        if (exists) throw new ResponseStatusException(HttpStatus.CONFLICT, "exists");
        var fav = new Favorite();
        fav.setCatId(r.catId());
        fav.setUserId(r.userId());
        fav = repo.save(fav);
        return map(fav);
    }

    public List<FavoriteResponse> list(Long userId){
        var list = (userId==null) ? repo.findAll() : repo.findByUserId(userId);
        return list.stream().map(this::map).toList();
    }

    public FavoriteResponse update(Long id, UpdateFavoriteRequest r){
        var fav = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (r.catId()!=null && !r.catId().isBlank()) fav.setCatId(r.catId());
        fav = repo.save(fav);
        return map(fav);
    }

    public void delete(Long id){
        if (!repo.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        repo.deleteById(id);
    }

    private FavoriteResponse map(Favorite f){
        return new FavoriteResponse(f.getId(), f.getCatId(), f.getUserId(), f.getCreatedAt());
    }
}

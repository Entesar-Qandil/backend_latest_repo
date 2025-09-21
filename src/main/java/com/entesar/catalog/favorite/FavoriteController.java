package com.entesar.catalog.favorite;

import com.entesar.catalog.favorite.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {
    private final FavoriteService svc;
    public FavoriteController(FavoriteService svc){ this.svc = svc; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FavoriteResponse create(@RequestBody CreateFavoriteRequest r){ return svc.create(r); }

    @GetMapping
    public List<FavoriteResponse> list(@RequestParam(required=false) Long userId){ return svc.list(userId); }

    @PutMapping("/{id}")
    public FavoriteResponse update(@PathVariable Long id, @RequestBody UpdateFavoriteRequest r){ return svc.update(id, r); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id){ svc.delete(id); }
}

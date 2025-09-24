package com.entesar.catalog.favorite;

import com.entesar.catalog.auth.User;
import com.entesar.catalog.auth.UserRepository;
import com.entesar.catalog.favorite.dto.CreateFavoriteRequest;
import com.entesar.catalog.favorite.dto.FavoriteResponse;
import com.entesar.catalog.favorite.dto.UpdateFavoriteRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {
    private final FavoriteService svc;
    private final UserRepository users;

    public FavoriteController(FavoriteService svc, UserRepository users) {
        this.svc = svc;
        this.users = users;
    }

    private Long currentUserId(Authentication auth) {
        String email = (String) auth.getPrincipal();
        User u = users.findByEmail(email).orElseThrow();
        return u.getId();
    }

    @GetMapping
    public List<FavoriteResponse> list(Authentication auth) {
        return svc.list(currentUserId(auth));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FavoriteResponse create(@RequestBody CreateFavoriteRequest r, Authentication auth) {
        return svc.create(currentUserId(auth), r.catId());
    }

    @PutMapping("/{id}")
    public FavoriteResponse update(@PathVariable Long id, @RequestBody UpdateFavoriteRequest r, Authentication auth) {
        return svc.update(id, r.catId(), currentUserId(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) {
        svc.delete(id, currentUserId(auth));
    }
}

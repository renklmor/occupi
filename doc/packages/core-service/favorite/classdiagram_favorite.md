```mermaid
classDiagram
direction BT

class FavoriteController {
    - UserFavoriteRepository favoriteRepository
    - UserRepository userRepository
    + getFavorites(Authentication) ResponseEntity~List~
    + addFavorite(String, Authentication) ResponseEntity~?~
    + removeFavorite(String, Authentication) ResponseEntity~?~
}

class UserFavoriteEntity {
    <<Entity>>
    - Integer userId
    - String roomName
    + getUserId() Integer
    + getRoomName() String
}

class UserFavoriteRepository {
    <<Interface>>
    + findAllByUserId(Integer) List~UserFavoriteEntity~
    + findByUserIdAndRoomName(Integer, String) Optional~UserFavoriteEntity~
    + deleteByUserIdAndRoomName(Integer, String) void
}

FavoriteController --> UserFavoriteRepository
FavoriteController --> UserRepository
UserFavoriteRepository ..> UserFavoriteEntity
```

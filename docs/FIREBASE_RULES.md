# Firebase Realtime Database rules

The wishlist and cart are stored per user at `users/{uid}/wishlist` and `users/{uid}/cart`.
Rules are applied in the Firebase console (Realtime Database, Rules), not by the app, so they must
be added by hand to your own Firebase project. Without them, a signed-in user could read or change
other users' carts.

Add the `users` block below to your existing rules and keep your other rules as they are.

```json
{
  "rules": {
    "users": {
      "$uid": {
        ".read": "auth != null && auth.uid === $uid",
        ".write": "auth != null && auth.uid === $uid",
        "cart": {
          "$productId": {
            ".validate": "newData.isNumber() && newData.val() >= 1 && newData.val() <= 99"
          }
        },
        "wishlist": {
          "$productId": {
            ".validate": "newData.val() === true"
          }
        }
      }
    }
  }
}
```

If your existing rules already grant access to `users/$uid` (for profile data), merge the `cart`
and `wishlist` validation into that block instead of replacing it.

## Data shape

| Path | Value |
| --- | --- |
| `users/{uid}/wishlist/{productId}` | `true` |
| `users/{uid}/cart/{productId}` | quantity, 1 to 99 |

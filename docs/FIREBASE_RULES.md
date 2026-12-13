# Firebase Realtime Database rules

The wishlist, cart and delivery addresses are stored per user at `users/{uid}/wishlist`, `users/{uid}/cart` and `users/{uid}/addresses`.
Rules are applied in the Firebase console (Realtime Database, Rules), not by the app, so they must
be added by hand to your own Firebase project. Without them, a signed-in user could read or change
other users' carts or addresses.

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
        },
        "addresses": {
          "$addressId": {
            ".validate": "newData.hasChildren(['recipientName', 'phone', 'town', 'street', 'primary', 'createdAt'])",
            "label": { ".validate": "newData.isString() && newData.val().length <= 40" },
            "recipientName": { ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 80" },
            "phone": { ".validate": "newData.isString() && newData.val().matches(/^\\+254[17][0-9]{8}$/)" },
            "town": { ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 80" },
            "street": { ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 200" },
            "primary": { ".validate": "newData.isBoolean()" },
            "createdAt": { ".validate": "newData.isNumber()" },
            "$other": { ".validate": false }
          }
        }
      }
    }
  }
}
```

If your existing rules already grant access to `users/$uid` (for profile data), merge the `cart`,
`wishlist` and `addresses` validation into that block instead of replacing it.

## Data shape

| Path | Value |
| --- | --- |
| `users/{uid}/wishlist/{productId}` | `true` |
| `users/{uid}/cart/{productId}` | quantity, 1 to 99 |
| `users/{uid}/addresses/{id}` | `{label, recipientName, phone, town, street, primary, createdAt}` |

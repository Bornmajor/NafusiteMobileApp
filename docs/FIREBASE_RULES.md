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
            ".validate": "newData.hasChildren(['recipientName', 'phone', 'primary', 'createdAt'])",
            "label": { ".validate": "newData.isString() && newData.val().length <= 40" },
            "recipientName": { ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 80" },
            "phone": { ".validate": "newData.isString() && newData.val().matches(/^\\+254[17][0-9]{8}$/)" },
            "county": { ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 40" },
            "area": { ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 80" },
            "additionalInfo": { ".validate": "newData.isString() && newData.val().length <= 200" },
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
| `users/{uid}/addresses/{id}` | `{label, recipientName, phone, county, area, additionalInfo, primary, createdAt}` |

## Orders and store settings

Orders live at the top level, not under the user, so they need their own block next to `users`. A customer
can create an order for themselves as pending payment, read only their own orders, and cancel while it is
still pending. Once an order is delivered or cancelled the customer can delete it, which only sets `archivedAt` (the
time): the order stays in the database for your records and the app hides it. A customer cannot delete an order that
is still in progress, cannot change anything else, and cannot remove `archivedAt` again; to bring an order back, delete
that field in the console. Nothing else can be changed from the app. The list of a customer's orders is a query on
`userId`, so the rules allow a read of `orders` only for that exact query, and `.indexOn` keeps it fast.

```json
{
  "rules": {
    "orders": {
      ".indexOn": ["userId"],
      ".read": "auth != null && query.orderByChild == 'userId' && query.equalTo == auth.uid",
      "$orderId": {
        ".read": "auth != null && data.child('userId').val() === auth.uid",
        ".write": "auth != null && ((!data.exists() && newData.child('userId').val() === auth.uid && newData.child('status').val() === 'PENDING_PAYMENT' && newData.child('payment/status').val() === 'PENDING') || (data.exists() && data.child('userId').val() === auth.uid && data.child('status').val() === 'PENDING_PAYMENT' && newData.child('status').val() === 'CANCELLED' && newData.child('total').val() === data.child('total').val() && newData.child('userId').val() === data.child('userId').val() && newData.child('payment/status').val() === data.child('payment/status').val()) || (data.exists() && data.child('userId').val() === auth.uid && !data.child('archivedAt').exists() && (data.child('status').val() === 'DELIVERED' || data.child('status').val() === 'CANCELLED') && newData.child('archivedAt').isNumber() && newData.child('status').val() === data.child('status').val() && newData.child('total').val() === data.child('total').val() && newData.child('subtotal').val() === data.child('subtotal').val() && newData.child('deliveryFee').val() === data.child('deliveryFee').val() && newData.child('userId').val() === data.child('userId').val() && newData.child('createdAt').val() === data.child('createdAt').val() && newData.child('payment/status').val() === data.child('payment/status').val()))",
        ".validate": "newData.hasChildren(['userId', 'status', 'items', 'subtotal', 'deliveryFee', 'total', 'address', 'payment', 'createdAt', 'updatedAt'])",
        "subtotal": { ".validate": "newData.isNumber() && newData.val() >= 0" },
        "deliveryFee": { ".validate": "newData.isNumber() && newData.val() >= 0" },
        "total": { ".validate": "newData.isNumber() && newData.val() >= 0" },
        "archivedAt": { ".validate": "newData.isNumber()" }
      }
    },
    "config": {
      ".read": "auth != null",
      ".write": false
    }
  }
}
```

**Do not paste this block on its own as your whole rules**: it only covers `orders` and `config`, so everything
else (products, categories, the user data) would be refused. Merge it into your existing rules, or paste the
"Complete example" at the end of this file instead. Then add the delivery fee by hand in the console, for example
`config/delivery/fee` = `300`. Without it checkout uses a fee of 0.

Optional extras under `config/delivery`, all whole shillings:

- `zones/nairobi` = `200`: a fee for one county. The key is the county name in lower case with words joined by
  dashes (`trans-nzoia`, `murang-a`, `uasin-gishu`). Counties without an entry use `fee`.
- `freeOver` = `10000`: delivery is free when the items total reaches this amount. Checkout tells the customer
  how much more to add.

The delivery fee is shown on the review step and saved on the order.

**Development only.** These rules cannot check that the totals match the real product prices, or that the
payment is real, so a customer who edits the app could write a cheaper order. A backend must place orders and
confirm payment before real customers use the app.

| Path | Value |
| --- | --- |
| `orders/{orderId}` | `{userId, status, items[], subtotal, deliveryFee, total, address{}, payment{}, createdAt, updatedAt, archivedAt}`. `archivedAt` is set only when the customer deletes a finished order |
| `config/delivery` | `{fee, zones{county-key: fee}, freeOver}`, whole shillings, edited by hand |

## Complete example

All the blocks above together with the catalog rules, ready to paste as the whole rules file. Remember to click
Publish in the console. The catalog is read by anyone and, as written here, can be changed by any signed-in user,
which is fine for development only: product management belongs to the backend and an admin account later.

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
            ".validate": "newData.hasChildren(['recipientName', 'phone', 'primary', 'createdAt'])",
            "label": {
              ".validate": "newData.isString() && newData.val().length <= 40"
            },
            "recipientName": {
              ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 80"
            },
            "phone": {
              ".validate": "newData.isString() && newData.val().matches(/^\\+254[17][0-9]{8}$/)"
            },
            "county": {
              ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 40"
            },
            "area": {
              ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 80"
            },
            "additionalInfo": {
              ".validate": "newData.isString() && newData.val().length <= 200"
            },
            "primary": {
              ".validate": "newData.isBoolean()"
            },
            "createdAt": {
              ".validate": "newData.isNumber()"
            },
            "$other": {
              ".validate": false
            }
          }
        }
      }
    },
    "orders": {
      ".indexOn": [
        "userId"
      ],
      ".read": "auth != null && query.orderByChild == 'userId' && query.equalTo == auth.uid",
      "$orderId": {
        ".read": "auth != null && data.child('userId').val() === auth.uid",
        ".write": "auth != null && ((!data.exists() && newData.child('userId').val() === auth.uid && newData.child('status').val() === 'PENDING_PAYMENT' && newData.child('payment/status').val() === 'PENDING') || (data.exists() && data.child('userId').val() === auth.uid && data.child('status').val() === 'PENDING_PAYMENT' && newData.child('status').val() === 'CANCELLED' && newData.child('total').val() === data.child('total').val() && newData.child('userId').val() === data.child('userId').val() && newData.child('payment/status').val() === data.child('payment/status').val()) || (data.exists() && data.child('userId').val() === auth.uid && !data.child('archivedAt').exists() && (data.child('status').val() === 'DELIVERED' || data.child('status').val() === 'CANCELLED') && newData.child('archivedAt').isNumber() && newData.child('status').val() === data.child('status').val() && newData.child('total').val() === data.child('total').val() && newData.child('subtotal').val() === data.child('subtotal').val() && newData.child('deliveryFee').val() === data.child('deliveryFee').val() && newData.child('userId').val() === data.child('userId').val() && newData.child('createdAt').val() === data.child('createdAt').val() && newData.child('payment/status').val() === data.child('payment/status').val()))",
        ".validate": "newData.hasChildren(['userId', 'status', 'items', 'subtotal', 'deliveryFee', 'total', 'address', 'payment', 'createdAt', 'updatedAt'])",
        "subtotal": {
          ".validate": "newData.isNumber() && newData.val() >= 0"
        },
        "deliveryFee": {
          ".validate": "newData.isNumber() && newData.val() >= 0"
        },
        "total": {
          ".validate": "newData.isNumber() && newData.val() >= 0"
        },
        "archivedAt": {
          ".validate": "newData.isNumber()"
        }
      }
    },
    "config": {
      ".read": "auth != null",
      ".write": false
    },
    "categories": {
      ".read": true,
      ".write": "auth != null"
    },
    "products": {
      ".read": true,
      ".write": "auth != null"
    }
  }
}
```

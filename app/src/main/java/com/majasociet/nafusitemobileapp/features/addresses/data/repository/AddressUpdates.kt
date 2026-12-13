package com.majasociet.nafusitemobileapp.features.addresses.data.repository

import com.majasociet.nafusitemobileapp.features.addresses.data.model.SavedAddressRemote
import com.majasociet.nafusitemobileapp.features.addresses.domain.model.MAX_ADDRESSES
import com.majasociet.nafusitemobileapp.features.orders.domain.model.KenyaCounties
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.KenyanPhone
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException

/** A saved address with its database key. */
internal data class StoredAddress(val id: String, val remote: SavedAddressRemote)

/**
 * Works out the single multi-path write for each address change, so the default flag is never left on zero
 * or two addresses. Pure functions with no Firebase in them, so the rules are easy to test.
 * Each result is a map for DatabaseReference.updateChildren; a null value deletes that path.
 */
internal object AddressUpdates {

    private val notFound = UserFacingException("That address is no longer available.", ErrorKind.NotFound)

    /**
     * Adds an address ([id] null, stored under [newId]) or changes the typed fields of an existing one.
     * A new address is the default when it is the first. Editing never touches the default flag.
     */
    fun forSave(
        existing: List<StoredAddress>,
        id: String?,
        newId: String,
        input: AddressInput,
        now: Long,
    ): Result<Map<String, Any?>> {
        val phone = KenyanPhone.normalize(input.phone)
            ?: return Result.failure(UserFacingException("Enter a valid Kenyan phone number."))
        if (!KenyaCounties.contains(input.county.trim())) {
            return Result.failure(UserFacingException("Choose a county from the list."))
        }
        val key = id ?: newId
        if (id != null) {
            if (existing.none { it.id == id }) return Result.failure(notFound)
        } else if (existing.size >= MAX_ADDRESSES) {
            return Result.failure(
                UserFacingException("You can save up to $MAX_ADDRESSES addresses. Delete one to add another.")
            )
        }
        val updates = mutableMapOf<String, Any?>(
            "$key/label" to input.label.trim(),
            "$key/recipientName" to input.recipientName.trim(),
            "$key/phone" to phone,
            "$key/county" to input.county.trim(),
            "$key/area" to input.area.trim(),
            "$key/additionalInfo" to input.additionalInfo.trim(),
            // An address saved before counties existed drops its old fields when edited
            "$key/town" to null,
            "$key/street" to null,
        )
        if (id == null) {
            updates["$key/primary"] = existing.isEmpty()
            updates["$key/createdAt"] = now
        }
        return Result.success(updates)
    }

    /**
     * Removes an address. If it was the default, the oldest remaining one becomes the default.
     * An address that is already gone gives an empty update.
     */
    fun forDelete(existing: List<StoredAddress>, id: String): Result<Map<String, Any?>> {
        val target = existing.firstOrNull { it.id == id } ?: return Result.success(emptyMap())
        val updates = mutableMapOf<String, Any?>(id to null)
        if (target.remote.primary) {
            existing.filter { it.id != id }.minByOrNull { it.remote.createdAt }?.let {
                updates["${it.id}/primary"] = true
            }
        }
        return Result.success(updates)
    }

    /** Sets the flag on [id] and clears it on every other address. */
    fun forSetDefault(existing: List<StoredAddress>, id: String): Result<Map<String, Any?>> {
        if (existing.none { it.id == id }) return Result.failure(notFound)
        return Result.success(existing.associate { "${it.id}/primary" to (it.id == id) })
    }
}

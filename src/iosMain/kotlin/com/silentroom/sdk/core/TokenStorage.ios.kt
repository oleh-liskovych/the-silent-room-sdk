package com.silentroom.sdk.core

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/**
 * Token store backed by the iOS Keychain.
 *
 * The token is filed as a generic password under [service]/[account] and marked
 * `AfterFirstUnlockThisDeviceOnly`: readable in the background once the device has been unlocked
 * after boot, and never carried to another device by a backup or a device transfer.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class KeychainTokenStorage(
    private val service: String = "com.silentroom.sdk",
    private val account: String = TOKEN_KEY
) : TokenStorage {

    override fun read(): String? {
        val query = KeychainQuery()
        try {
            query.put(kSecClass, kSecClassGenericPassword)
            query.putString(kSecAttrService, service)
            query.putString(kSecAttrAccount, account)
            query.put(kSecReturnData, kCFBooleanTrue)
            query.put(kSecMatchLimit, kSecMatchLimitOne)

            return memScoped {
                val result = alloc<CFTypeRefVar>()
                if (SecItemCopyMatching(query.dictionary, result.ptr) != errSecSuccess) {
                    return@memScoped null
                }
                val data = CFBridgingRelease(result.value) as? NSData ?: return@memScoped null
                NSString.create(data = data, encoding = NSUTF8StringEncoding) as String?
            }
        } finally {
            query.release()
        }
    }

    override fun write(token: String?) {
        // The Keychain has no upsert, so any existing item goes first.
        val delete = KeychainQuery()
        try {
            delete.put(kSecClass, kSecClassGenericPassword)
            delete.putString(kSecAttrService, service)
            delete.putString(kSecAttrAccount, account)
            SecItemDelete(delete.dictionary)
        } finally {
            delete.release()
        }

        if (token == null) return
        val data = (token as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return

        val add = KeychainQuery()
        try {
            add.put(kSecClass, kSecClassGenericPassword)
            add.putString(kSecAttrService, service)
            add.putString(kSecAttrAccount, account)
            add.putData(kSecValueData, data)
            add.put(kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
            SecItemAdd(add.dictionary, null)
        } finally {
            add.release()
        }
    }
}

/**
 * A CoreFoundation dictionary for one Keychain call, plus the retains taken to fill it.
 * [release] must run once the call returns — the dictionary retains its values itself.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class KeychainQuery {

    val dictionary: CFMutableDictionaryRef? = CFDictionaryCreateMutable(
        kCFAllocatorDefault,
        0.convert(),
        kCFTypeDictionaryKeyCallBacks.ptr,
        kCFTypeDictionaryValueCallBacks.ptr
    )

    private val retained = mutableListOf<COpaquePointer>()

    /** Adds a value the SDK does not own — a `kSec*` constant. */
    fun put(key: CFStringRef?, value: COpaquePointer?) {
        CFDictionaryAddValue(dictionary, key, value)
    }

    fun putString(key: CFStringRef?, value: String) {
        val reference: COpaquePointer? = CFBridgingRetain(value as NSString)
        reference?.let { retained += it }
        CFDictionaryAddValue(dictionary, key, reference)
    }

    fun putData(key: CFStringRef?, value: NSData) {
        val reference: COpaquePointer? = CFBridgingRetain(value)
        reference?.let { retained += it }
        CFDictionaryAddValue(dictionary, key, reference)
    }

    fun release() {
        retained.forEach { CFRelease(it) }
        retained.clear()
        dictionary?.let { CFRelease(it) }
    }
}

actual fun defaultTokenStorage(): TokenStorage = KeychainTokenStorage()
package com.charlie.assistant.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract

data class ContactoEncontrado(val nombre: String, val numero: String, val contactId: String)

/**
 * Reemplaza la agenda "contactos" del prototipo (guardada en localStorage) por la
 * agenda REAL del dispositivo, vía ContactsContract. Requiere READ_CONTACTS / WRITE_CONTACTS.
 */
class ContactsRepository(private val context: Context) {

    /** Busca contactos cuyo nombre contenga [query]. Puede devolver 0, 1 o varios (ambigüedad). */
    fun buscarPorNombre(query: String): List<ContactoEncontrado> {
        val resultados = mutableListOf<ContactoEncontrado>()
        val resolver = context.contentResolver
        val cursor = resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$query%"),
            null
        )
        cursor?.use {
            val idxId = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val idxName = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val idxNumber = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                resultados.add(
                    ContactoEncontrado(
                        nombre = it.getString(idxName) ?: query,
                        numero = it.getString(idxNumber) ?: "",
                        contactId = it.getString(idxId) ?: ""
                    )
                )
            }
        }
        return resultados
    }

    /** Inserta un contacto nuevo directamente en la agenda real (requiere WRITE_CONTACTS). */
    fun guardarContacto(nombre: String, numero: String): Boolean {
        return try {
            val ops = ArrayList<ContentValues>()
            val rawContactUri = context.contentResolver.insert(
                ContactsContract.RawContacts.CONTENT_URI, ContentValues()
            ) ?: return false
            val rawContactId = android.content.ContentUris.parseId(rawContactUri)

            val nameValues = ContentValues().apply {
                put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                put(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, nombre)
            }
            context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, nameValues)

            val phoneValues = ContentValues().apply {
                put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                put(ContactsContract.CommonDataKinds.Phone.NUMBER, numero)
                put(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
            }
            context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, phoneValues)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Fallback: abre la pantalla nativa de "nuevo contacto" prellenada, por si falta el permiso de escritura. */
    fun intentInsertarContacto(nombre: String, numero: String): Intent {
        return Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.NAME, nombre)
            putExtra(ContactsContract.Intents.Insert.PHONE, numero)
        }
    }
}

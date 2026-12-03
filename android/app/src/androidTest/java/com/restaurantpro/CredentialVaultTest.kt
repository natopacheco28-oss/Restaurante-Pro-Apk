package com.restaurantpro

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.restaurantpro.network.CredentialVault
import org.junit.Assert.*
import org.junit.Test

class CredentialVaultTest {
    @Test fun encryptedRememberSurvivesRecreationAndIsScopedAndForgettable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vault = CredentialVault(context)
        try {
            for (mode in listOf("principal", "mesero", "cocina")) {
                val saved = CredentialVault.Login("test-user-$mode", "test-password-$mode")
                vault.save(mode, "192.168.33.2", 5514, saved)
                assertEquals(saved, CredentialVault(context).read(mode, "192.168.33.2", 5514))
                if (mode != "principal") {
                    assertNull(vault.read(mode, "192.168.33.3", 5514))
                    assertNull(vault.read(mode, "192.168.33.2", 5515))
                }
                val raw = context.getSharedPreferences("remembered-logins", Context.MODE_PRIVATE).all.values.joinToString()
                assertFalse(raw.contains(saved.password)); assertFalse(raw.contains(saved.user))
                vault.forget(mode, "192.168.33.2", 5514)
                assertNull(vault.read(mode, "192.168.33.2", 5514))
            }
        } finally {
            for (mode in listOf("principal", "mesero", "cocina")) vault.forget(mode, "192.168.33.2", 5514)
        }
    }
}

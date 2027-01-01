package com.vector.wifidoctor;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.json.*;
final class Vault {
 private static final String ALIAS="wifi_doctor_vault_v1";
 static void prepare() throws Exception {KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(!ks.containsAlias(ALIAS)){KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).setUserAuthenticationRequired(true).setUserAuthenticationParameters(20,KeyProperties.AUTH_BIOMETRIC_STRONG|KeyProperties.AUTH_DEVICE_CREDENTIAL).build());g.generateKey();}}
 private static SecretKey key() throws Exception {KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return (SecretKey)ks.getKey(ALIAS,null);}
 static boolean exists(Context c){return History.prefs(c).contains("vault");}
 static void save(Context c,String user,String pass) throws Exception {Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(Cipher.ENCRYPT_MODE,key());JSONObject o=new JSONObject();o.put("user",user);o.put("password",pass);byte[] enc=x.doFinal(o.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));History.prefs(c).edit().putString("vault",Base64.encodeToString(enc,Base64.NO_WRAP)+"."+Base64.encodeToString(x.getIV(),Base64.NO_WRAP)).apply();}
 static JSONObject read(Context c)throws Exception {String[] s=History.prefs(c).getString("vault","").split("\\.");if(s.length!=2)throw new Exception("No saved login");Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(s[1],Base64.NO_WRAP)));return new JSONObject(new String(x.doFinal(Base64.decode(s[0],Base64.NO_WRAP)),java.nio.charset.StandardCharsets.UTF_8));}
 static void erase(Context c)throws Exception {History.prefs(c).edit().remove("vault").apply();KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);ks.deleteEntry(ALIAS);}
}

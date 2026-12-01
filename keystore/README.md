# Release signing key

`release.jks` is the release signing key for this fork (PKCS12, alias `streamflix`, valid until 2054).
Every build from `.github/workflows/build-apk.yml` is signed with it, so new APKs install over old ones.

The password is not in the repo. It is the `SIGNING_STORE_PASSWORD` Actions secret (store and key share it).
Don't lose the keystore or the password: without them, users have to uninstall to update.

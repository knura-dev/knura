# Publishing knura-core to Maven Central

`knura-core` is published as `io.knura:knura-core`, so other projects can use it with one line:

```kotlin
// build.gradle.kts
dependencies { implementation("io.knura:knura-core:0.9.0") }
```

```xml
<!-- pom.xml -->
<dependency>
  <groupId>io.knura</groupId>
  <artifactId>knura-core</artifactId>
  <version>0.9.0</version>
</dependency>
```

The first version on Maven Central is the first release made after this setup (0.9.0). Only `knura-core` is published. The simulated tag in its test fixtures stays out of the library.

## One-time setup

The `io.knura` namespace is verified on the [Central Portal](https://central.sonatype.com) with a
TXT record on knura.io. Then add these in GitHub: **Settings > Environments > New environment**,
name it `maven-central`, and add four environment secrets:

| Secret | Where it comes from |
| --- | --- |
| `MAVEN_CENTRAL_USERNAME` | Central Portal > View Account > Generate User Token: the username |
| `MAVEN_CENTRAL_PASSWORD` | the same token's password |
| `SIGNING_KEY` | `gpg --armor --export-secret-keys <KEY ID>`: the whole block, BEGIN and END lines included |
| `SIGNING_KEY_PASSWORD` | the key's passphrase |

The signing key's public half must be on a key server (`gpg --keyserver keys.openpgp.org --send-keys <KEY ID>`,
then confirm the email it sends) so Maven Central can check the signatures. The user token expires:
make a new one before it does and replace the two `MAVEN_CENTRAL_*` secrets.

## Each release

1. Make the GitHub release as usual (tag `v0.9.0`). Then **Actions > Publish knura-core > Run
   workflow**, and type the same version without the v (`0.9.0`). It publishes the code at that tag.
2. When it is green, open [central.sonatype.com > Deployments](https://central.sonatype.com/publishing/deployments).
   The upload shows as Validated. Check the files, then press **Publish**.
3. It appears on Maven Central within about 30 minutes, and in search a few hours later.

A published version can never be changed or removed. If something is wrong, press **Drop**
instead of Publish, fix it, and run the workflow again.

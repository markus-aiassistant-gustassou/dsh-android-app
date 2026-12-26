# Regras do R8 para o build release.
# As bibliotecas (Material, AppCompat e WebKit) trazem as regras de consumidor
# proprias. A ponte com a pagina usa WebMessageListener registrado por API, sem
# reflexao nem interface JS anotada, mas as classes abaixo sao pontos de
# entrada do Android, da ponte ou de codecs persistidos e ficam protegidas por
# nome para auditoria do release.
-keepattributes Signature, InnerClasses, EnclosingMethod

-keep class dev.markus.dsh.web.DshNotifyBridge { *; }
-keep class androidx.core.content.FileProvider { *; }
-keep class dev.markus.dsh.integrations.DshTileService { *; }
-keep class dev.markus.dsh.notifications.NotifyService { *; }
-keep class dev.markus.dsh.notifications.NotificationActionReceiver { *; }
-keep class dev.markus.dsh.integrations.ShareReceiveActivity { *; }

# Codecs de credenciais, perfis e perfis de acesso.
-keep class dev.markus.dsh.config.CredentialCipher { *; }
-keep class dev.markus.dsh.config.CredentialFormat { *; }
-keep class dev.markus.dsh.config.CredentialCipher$EncryptResult { *; }
-keep class dev.markus.dsh.config.AccessProfileCodec { *; }
-keep class dev.markus.dsh.config.AccessProfile { *; }
-keep class dev.markus.dsh.config.CustomProfileCodec { *; }
-keep class dev.markus.dsh.config.CustomProfileBundleCodec { *; }
-keep class dev.markus.dsh.config.CustomProfile { *; }
-keep class dev.markus.dsh.config.AccessProfileSnapshot { *; }
-keep class dev.markus.dsh.config.AccessProfileSnapshotCodec { *; }
-keep class dev.markus.dsh.config.ProfileExportCodec { *; }
-keep class dev.markus.dsh.config.ProfileCredentialTransfer { *; }
-keep class dev.markus.dsh.config.ProfileApplyRules { *; }

# Os scripts e CSS em res/raw sao referenciados por R.raw no codigo; o
# res/raw/keep.xml reforca a retencao quando shrinkResources esta ativo.

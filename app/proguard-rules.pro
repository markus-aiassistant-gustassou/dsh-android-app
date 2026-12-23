# Regras do R8 para o build release.
# As bibliotecas (Material, AppCompat e WebKit) trazem as regras de consumidor
# proprias. A ponte com a pagina usa WebMessageListener registrado por API, sem
# reflexao nem interface JS anotada, entao nenhuma classe precisa de keep por
# nome. Este arquivo guarda apenas atributos uteis de diagnostico e de testes
# de reflexao das bibliotecas.
-keepattributes Signature, InnerClasses, EnclosingMethod

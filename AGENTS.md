# Continuidade do projeto

Antes de trabalhar, leia README.md, ROADMAP.md, PROGRESS.md, CHANGELOG.md e docs/USB_PROTOCOL.md. Preserve alterações existentes e atualize estes registros quando o comportamento ou o estado mudar. O objetivo inicial é validar a interface USB antes de expandir a interface ou as funcionalidades.

Use apenas comandos e valores confirmados no projeto original. Nunca implemente firmware, reset de fábrica ou gravações fora do escopo verificado. Não exija root e não force liberação de interfaces HID. Não declare validação física sem observação no hardware. Preserve GPL-3.0 e os créditos. Rode os testes e a compilação quando disponíveis. Mantenha as traduções pt-BR e inglês e explique as limitações nos registros.

Na fase 2, use Lighting.kt para os modos, Board.kt para o mapa ABNT2 e Profiles.kt para o formato JSON. Exercite o modo demonstração sem permissão USB e preserve o bloqueio no controlador. Não registre dados de teclas digitadas. Antes de release, confira o certificado, versionCode, versionName, nome do artefato e tag.

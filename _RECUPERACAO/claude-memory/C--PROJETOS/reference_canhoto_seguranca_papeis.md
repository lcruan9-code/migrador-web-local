---
name: reference_canhoto_seguranca_papeis
description: "Canhoto Digital — @PreAuthorize NÃO funciona neste projeto (falta @EnableMethodSecurity); papel se confere à mão no controller, e rota de login precisa entrar no permitAll"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 2135f41d-8416-4e55-8dd5-0f2c02e148ea
  modified: 2026-09-15T19:53:34.735Z
---

Como a autorização realmente funciona no backend do [[project_canhoto_digital]], descoberto em 15/09/2026 ao construir o portal da revenda.

**`@PreAuthorize` é ignorado — em silêncio.** O projeto não habilita `@EnableMethodSecurity`. Anotar um método com `@PreAuthorize("hasRole('X')")` compila, sobe, não avisa nada — e a rota fica acessível a **qualquer usuário autenticado**, inclusive um MOTORISTA. Foi exatamente o que aconteceu com os endpoints de `/api/v1/reseller/*` até serem corrigidos.

**O padrão real é checagem à mão no controller**, como `OwnerController.checkOwner` e `ResellerController.checkReseller`:

```java
private void checkReseller(AppPrincipal principal) {
    if (principal == null || principal.role() != Role.RESELLER) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso restrito a revendas.");
    }
}
```

**`AppPrincipal` entra como parâmetro simples, sem anotação** — quem injeta é o `AppPrincipalArgumentResolver`, que lê o JWT do contexto. Não usar `@AuthenticationPrincipal`: o principal do Spring ali é um `Jwt`, não um `AppPrincipal`.

**`hasAuthority("ROLE_X")` no SecurityConfig também não serve** para o papel do painel: não há `JwtAuthenticationConverter` mapeando a claim `role` para authority. O único `hasAuthority` que existe é `ROLE_INTEGRACAO`, e quem o concede é o `apiKeyFilter`, não o JWT.

**Rota de login nova precisa entrar no `permitAll`.** `SecurityConfig` termina em `.anyRequest().authenticated()`, então um `/auth/login` fora da lista exige o token que só ele emite — e responde 401 para qualquer credencial, inclusive a correta. Foi o que segurou `/api/v1/reseller/auth/login`.

**How to apply:** ao criar endpoint novo com papel próprio — (1) liberar o login em `SecurityConfig`; (2) conferir o papel à mão no controller; (3) provar em produção com quatro chamadas: papel certo → 200, outro papel → 403, sem token → 401, senha errada → 401. Só o teste do "outro papel" pega a falha do `@PreAuthorize` inerte.

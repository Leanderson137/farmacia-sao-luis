/**
 * Peças usadas por todos os módulos, cada pasta com um assunto só:
 * <ul>
 *   <li>erro: {@code ApiException} e o tratador que transforma erros em respostas {"message": "..."};</li>
 *   <li>validacao: regras dos Requests (@Cpf, @Cnpj, @Valor, @DataValida...) e a ordem das mensagens;</li>
 *   <li>web: ajustes das requisições (corpo vazio, textos da URL) e a resposta só com mensagem;</li>
 *   <li>operador: em nome de quem as operações são registradas (o sistema não tem login);</li>
 *   <li>util: números, datas e textos.</li>
 * </ul>
 */
@org.springframework.modulith.ApplicationModule(displayName = "Comum", type = org.springframework.modulith.ApplicationModule.Type.OPEN)
package br.com.farmaciasaoluis.comum;

package br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application;

import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.AuthenticationService.TokensResponseDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.auth.CadastrarUsuarioDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.auth.UsernamePasswordCredentialsDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.usuario.UsuarioDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.mapper.UsuarioMapper;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.validator.UsuarioValidator;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.UsuarioRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.security.CustomAuthentication;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.security.RefreshTokenService;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.security.RefreshTokenService.RefreshTokenEmitidoDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.security.RefreshTokenService.RefreshTokenRotacionadoDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.security.services.JwtService;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Role;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @InjectMocks
    AuthenticationService authenticationService;
    @Mock
    UsuarioRepository repository;
    @Mock
    UsuarioMapper mapper;
    @Mock
    UsuarioValidator validator;
    @Mock
    JwtService jwtService;
    @Mock
    BCryptPasswordEncoder passwordEncoder;
    @Mock
    RefreshTokenService refreshTokenService;
    @Mock
    AuthenticationConfiguration authenticationConfiguration;
    @Mock
    AuthenticationManager authenticationManager;

    UUID id;
    Usuario usuario;
    UsuarioDTO usuarioDTOExpected;

    @BeforeEach
    void setup() {
        id = UUID.randomUUID();

        usuario = new Usuario(
                id,
                "nome teste",
                "teste@email.com",
                "password",
                Role.CLIENTE,
                new ArrayList<>(),
                true,
                null,
                null,
                id,
                0L
        );

        usuarioDTOExpected = new UsuarioDTO(
                id,
                "nome teste",
                "teste@email.com",
                Role.CLIENTE,
                true
        );
    }

    @Test
    @DisplayName("Deve cadastrar usuário")
    void deveCadastrarUsuario() {
        // Preparando cenário
        CadastrarUsuarioDTO cadastrarUsuarioDTO = new CadastrarUsuarioDTO(
                "nome teste",
                "teste@email.com",
                "password",
                Role.CLIENTE
        );

        when(mapper.fromCommand(cadastrarUsuarioDTO)).thenReturn(usuario);
        when(passwordEncoder.encode("password")).thenReturn("senha-criptografada");
        when(repository.save(usuario)).thenReturn(usuario);
        when(mapper.toDTO(usuario)).thenReturn(usuarioDTOExpected);

        // Execução
        UsuarioDTO usuarioDTO = authenticationService.cadastrarUsuario(cadastrarUsuarioDTO);

        // Verificação
        assertThat(usuarioDTO).isEqualTo(usuarioDTOExpected);
        assertThat(usuario.getSenha()).isEqualTo("senha-criptografada");
        verify(mapper).fromCommand(cadastrarUsuarioDTO);
        verify(passwordEncoder).encode("password");
        verify(validator).validarCadastro(usuario);
        verify(repository).save(usuario);
        verify(mapper).toDTO(usuario);
    }

    @Test
    @DisplayName("Deve autenticar usuário")
    void deveAutenticarUsuario() throws Exception {
        // Preparando cenário
        UsernamePasswordCredentialsDTO credentials = new UsernamePasswordCredentialsDTO(
                "teste@email.com",
                "password"
        );

        CustomAuthentication customAuthentication = new CustomAuthentication(usuario);
        ZonedDateTime accessTokenExpiresAt = ZonedDateTime.now().plusMinutes(15);
        ZonedDateTime refreshTokenExpiresAt = ZonedDateTime.now().plusDays(7);
        RefreshTokenEmitidoDTO refreshTokenEmitidoDTO = new RefreshTokenEmitidoDTO(
                "refresh-token",
                refreshTokenExpiresAt
        );

        when(authenticationConfiguration.getAuthenticationManager()).thenReturn(authenticationManager);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(customAuthentication);
        when(jwtService.generateAccessToken(anyMap(), eq(usuario))).thenReturn("access-token");
        when(refreshTokenService.criar(usuario)).thenReturn(refreshTokenEmitidoDTO);
        when(jwtService.extractExpiration("access-token")).thenReturn(accessTokenExpiresAt);

        // Execução
        TokensResponseDTO tokensResponseDTO = authenticationService.autenticar(credentials);

        // Verificação
        assertThat(tokensResponseDTO.accessToken()).isEqualTo("access-token");
        assertThat(tokensResponseDTO.refreshToken()).isEqualTo("refresh-token");
        assertThat(tokensResponseDTO.accessTokenExpiresAt()).isEqualTo(accessTokenExpiresAt);
        assertThat(tokensResponseDTO.refreshTokenExpiresAt()).isEqualTo(refreshTokenExpiresAt);
        verify(authenticationConfiguration).getAuthenticationManager();
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(jwtService).generateAccessToken(anyMap(), eq(usuario));
        verify(refreshTokenService).criar(usuario);
        verify(jwtService).extractExpiration("access-token");
    }

    @Test
    @DisplayName("Deve lançar erro quando autenticação não for CustomAuthentication")
    void deveLancarErroQuandoAutenticacaoNaoForCustomAuthentication() throws Exception {
        // Preparando cenário
        UsernamePasswordCredentialsDTO credentials = new UsernamePasswordCredentialsDTO(
                "teste@email.com",
                "password"
        );
        Authentication authentication = mock(Authentication.class);

        when(authenticationConfiguration.getAuthenticationManager()).thenReturn(authenticationManager);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);

        // Execução
        var erro = catchThrowable(() -> authenticationService.autenticar(credentials));

        // Verificação
        assertThat(erro).isInstanceOf(RuntimeException.class);
        verify(refreshTokenService, never()).criar(any());
        verify(jwtService, never()).generateAccessToken(anyMap(), any());
    }

    @Test
    @DisplayName("Deve gerar tokens")
    void deveGerarTokens() {
        // Preparando cenário
        ZonedDateTime accessTokenExpiresAt = ZonedDateTime.now().plusMinutes(15);
        ZonedDateTime refreshTokenExpiresAt = ZonedDateTime.now().plusDays(7);
        RefreshTokenEmitidoDTO refreshTokenEmitidoDTO = new RefreshTokenEmitidoDTO(
                "refresh-token",
                refreshTokenExpiresAt
        );

        when(jwtService.generateAccessToken(anyMap(), eq(usuario))).thenReturn("access-token");
        when(refreshTokenService.criar(usuario)).thenReturn(refreshTokenEmitidoDTO);
        when(jwtService.extractExpiration("access-token")).thenReturn(accessTokenExpiresAt);

        // Execução
        TokensResponseDTO tokensResponseDTO = authenticationService.gerarTokens(usuario);

        // Verificação
        assertThat(tokensResponseDTO.accessToken()).isEqualTo("access-token");
        assertThat(tokensResponseDTO.refreshToken()).isEqualTo("refresh-token");
        assertThat(tokensResponseDTO.accessTokenExpiresAt()).isEqualTo(accessTokenExpiresAt);
        assertThat(tokensResponseDTO.refreshTokenExpiresAt()).isEqualTo(refreshTokenExpiresAt);
        verify(jwtService).generateAccessToken(Map.of("role", usuario.getRole().toString()), usuario);
        verify(refreshTokenService).criar(usuario);
        verify(jwtService).extractExpiration("access-token");
    }

    @Test
    @DisplayName("Deve rotacionar refresh token")
    void deveRotacionarRefreshToken() {
        // Preparando cenário
        String refreshTokenAtual = "refresh-token-atual";
        ZonedDateTime accessTokenExpiresAt = ZonedDateTime.now().plusMinutes(15);
        ZonedDateTime refreshTokenExpiresAt = ZonedDateTime.now().plusDays(7);

        RefreshTokenEmitidoDTO novoRefreshToken = new RefreshTokenEmitidoDTO(
                "novo-refresh-token",
                refreshTokenExpiresAt
        );
        RefreshTokenRotacionadoDTO tokenRotacionado = new RefreshTokenRotacionadoDTO(
                usuario,
                novoRefreshToken
        );

        when(refreshTokenService.rotacionar(refreshTokenAtual)).thenReturn(tokenRotacionado);
        when(jwtService.generateAccessToken(usuario)).thenReturn("novo-access-token");
        when(jwtService.extractExpiration("novo-access-token")).thenReturn(accessTokenExpiresAt);

        // Execução
        TokensResponseDTO tokensResponseDTO = authenticationService.rotacionar(refreshTokenAtual);

        // Verificação
        assertThat(tokensResponseDTO.accessToken()).isEqualTo("novo-access-token");
        assertThat(tokensResponseDTO.refreshToken()).isEqualTo("novo-refresh-token");
        assertThat(tokensResponseDTO.accessTokenExpiresAt()).isEqualTo(accessTokenExpiresAt);
        assertThat(tokensResponseDTO.refreshTokenExpiresAt()).isEqualTo(refreshTokenExpiresAt);
        verify(refreshTokenService).rotacionar(refreshTokenAtual);
        verify(jwtService).generateAccessToken(usuario);
        verify(jwtService).extractExpiration("novo-access-token");
    }

    @Test
    @DisplayName("Deve revogar refresh token")
    void deveRevogarRefreshToken() {
        // Preparando cenário
        String refreshToken = "refresh-token";

        // Execução
        authenticationService.revogarRefreshToken(refreshToken);

        // Verificação
        verify(refreshTokenService).revogar(refreshToken);
    }
}
package br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application;

import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.produto.ProdutoDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.exception.NaoEncontradoException;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.exception.OperacaoNaoPermitidaException;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.mapper.ProdutoMapper;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.query_filters.RequisicaoFiltroProduto;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.ItemPedidoRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.ProdutoRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Produto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @InjectMocks
    ProdutoService produtoService;
    @Mock
    ProdutoRepository repository;
    @Mock
    ItemPedidoRepository itemRepository;
    @Mock
    ProdutoMapper mapper;

    UUID id;
    Produto produto;
    ProdutoDTO produtoDTOExpected;

    @BeforeEach
    void setup() {
        id = UUID.randomUUID();

        produto = new Produto();
        produto.setId(id);
        produto.setNome("Produto teste");
        produto.setPrecoUnitario(new BigDecimal("100.00"));

        produtoDTOExpected = new ProdutoDTO(
                id,
                "Produto teste",
                new BigDecimal("100.00")
        );
    }

    @Test
    @DisplayName("Deve cadastrar produto")
    void deveCadastrarProduto() {
        // Preparando cenário
        ProdutoDTO produtoDTOParaCadastrar = new ProdutoDTO(
                null,
                "Produto teste",
                new BigDecimal("100.00")
        );

        when(mapper.fromDtoToProduto(produtoDTOParaCadastrar)).thenReturn(produto);
        when(repository.save(produto)).thenReturn(produto);
        when(mapper.toDto(produto)).thenReturn(produtoDTOExpected);

        // Execução
        ProdutoDTO produtoDTO = produtoService.cadastrar(produtoDTOParaCadastrar);

        // Verificação
        assertThat(produtoDTO).isEqualTo(produtoDTOExpected);
        verify(mapper).fromDtoToProduto(produtoDTOParaCadastrar);
        verify(repository).save(produto);
        verify(mapper).toDto(produto);
    }

    @Test
    @DisplayName("Deve listar produtos")
    void deveListarProdutos() {
        // Preparando cenário
        Produto produto1 = new Produto();
        produto1.setId(UUID.randomUUID());
        produto1.setNome("Produto teste 1");
        produto1.setPrecoUnitario(new BigDecimal("100.00"));

        Produto produto2 = new Produto();
        produto2.setId(UUID.randomUUID());
        produto2.setNome("Produto teste 2");
        produto2.setPrecoUnitario(new BigDecimal("200.00"));

        ProdutoDTO produtoDTO1 = new ProdutoDTO(
                produto1.getId(),
                "Produto teste 1",
                new BigDecimal("100.00")
        );
        ProdutoDTO produtoDTO2 = new ProdutoDTO(
                produto2.getId(),
                "Produto teste 2",
                new BigDecimal("200.00")
        );

        List<Produto> produtos = List.of(produto1, produto2);
        PageRequest pageRequest = PageRequest.of(0, 10);
        Page<Produto> expectedPageReturn = new PageImpl<>(
                produtos,
                pageRequest,
                produtos.size()
        );
        RequisicaoFiltroProduto requisicaoFiltro = new RequisicaoFiltroProduto();

        when(repository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(expectedPageReturn);
        when(mapper.toDto(produto1)).thenReturn(produtoDTO1);
        when(mapper.toDto(produto2)).thenReturn(produtoDTO2);

        // Execução
        Page<ProdutoDTO> pagina = produtoService.listar(pageRequest, requisicaoFiltro);

        // Verificação
        assertThat(pagina.getContent()).containsExactly(produtoDTO1, produtoDTO2);
        assertThat(pagina.getTotalElements()).isEqualTo(2);
        assertThat(pagina.getNumber()).isZero();
        assertThat(pagina.getSize()).isEqualTo(10);
        verify(repository).findAll(any(Specification.class), any(PageRequest.class));
        verify(mapper).toDto(produto1);
        verify(mapper).toDto(produto2);
    }

    @Test
    @DisplayName("Deve buscar produto por ID")
    void deveBuscarProdutoPorId() {
        // Preparando cenário
        when(repository.findById(id)).thenReturn(Optional.of(produto));
        when(mapper.toDto(produto)).thenReturn(produtoDTOExpected);

        // Execução
        ProdutoDTO produtoDTO = produtoService.buscarPorId(id);

        // Verificação
        assertThat(produtoDTO).isEqualTo(produtoDTOExpected);
        verify(repository).findById(id);
        verify(mapper).toDto(produto);
    }

    @Test
    @DisplayName("Deve lançar erro ao buscar produto inexistente")
    void deveLancarErroAoBuscarProdutoInexistente() {
        // Preparando cenário
        when(repository.findById(id)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> produtoService.buscarPorId(id));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    @DisplayName("Deve atualizar produto")
    void deveAtualizarProduto() {
        // Preparando cenário
        ProdutoDTO dadosAtualizados = new ProdutoDTO(
                id,
                "Produto atualizado",
                new BigDecimal("150.00")
        );

        when(repository.findById(id)).thenReturn(Optional.of(produto));
        when(repository.save(produto)).thenReturn(produto);

        // Execução
        Produto produtoAtualizado = produtoService.atualizar(id, dadosAtualizados);

        // Verificação
        assertThat(produtoAtualizado).isEqualTo(produto);
        assertThat(produto.getNome()).isEqualTo("Produto atualizado");
        assertThat(produto.getPrecoUnitario()).isEqualByComparingTo(new BigDecimal("150.00"));
        verify(repository).findById(id);
        verify(repository).save(produto);
    }

    @Test
    @DisplayName("Deve atualizar somente o nome do produto")
    void deveAtualizarSomenteONomeDoProduto() {
        // Preparando cenário
        ProdutoDTO dadosAtualizados = new ProdutoDTO(
                id,
                "Produto atualizado",
                null
        );

        when(repository.findById(id)).thenReturn(Optional.of(produto));
        when(repository.save(produto)).thenReturn(produto);

        // Execução
        produtoService.atualizar(id, dadosAtualizados);

        // Verificação
        assertThat(produto.getNome()).isEqualTo("Produto atualizado");
        assertThat(produto.getPrecoUnitario()).isEqualByComparingTo(new BigDecimal("100.00"));
        verify(repository).save(produto);
    }

    @Test
    @DisplayName("Deve atualizar somente o preço unitário do produto")
    void deveAtualizarSomenteOPrecoUnitarioDoProduto() {
        // Preparando cenário
        ProdutoDTO dadosAtualizados = new ProdutoDTO(
                id,
                null,
                new BigDecimal("250.00")
        );

        when(repository.findById(id)).thenReturn(Optional.of(produto));
        when(repository.save(produto)).thenReturn(produto);

        // Execução
        produtoService.atualizar(id, dadosAtualizados);

        // Verificação
        assertThat(produto.getNome()).isEqualTo("Produto teste");
        assertThat(produto.getPrecoUnitario()).isEqualByComparingTo(new BigDecimal("250.00"));
        verify(repository).save(produto);
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar atualizar produto inexistente")
    void deveLancarErroAoTentarAtualizarProdutoInexistente() {
        // Preparando cenário
        UUID idInexistente = UUID.randomUUID();
        ProdutoDTO dadosAtualizados = new ProdutoDTO(
                idInexistente,
                "Produto atualizado",
                new BigDecimal("150.00")
        );

        when(repository.findById(idInexistente)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> produtoService.atualizar(idInexistente, dadosAtualizados));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Deve deletar produto")
    void deveDeletarProduto() {
        // Preparando cenário
        when(repository.findById(id)).thenReturn(Optional.of(produto));
        when(itemRepository.existsByProduto_Id(id)).thenReturn(false);

        // Execução
        produtoService.deletar(id);

        // Verificação
        verify(repository).findById(id);
        verify(itemRepository).existsByProduto_Id(id);
        verify(repository).delete(produto);
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar deletar produto inexistente")
    void deveLancarErroAoTentarDeletarProdutoInexistente() {
        // Preparando cenário
        when(repository.findById(id)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> produtoService.deletar(id));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
        verify(itemRepository, never()).existsByProduto_Id(any());
        verify(repository, never()).delete(any(Produto.class));
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar deletar produto vinculado a pedido")
    void deveLancarErroAoTentarDeletarProdutoVinculadoAPedido() {
        // Preparando cenário
        when(repository.findById(id)).thenReturn(Optional.of(produto));
        when(itemRepository.existsByProduto_Id(id)).thenReturn(true);

        // Execução
        var erro = catchThrowable(() -> produtoService.deletar(id));

        // Verificação
        assertThat(erro).isInstanceOf(OperacaoNaoPermitidaException.class);
        verify(repository).findById(id);
        verify(itemRepository).existsByProduto_Id(id);
        verify(repository, never()).delete(any(Produto.class));
    }
}
import { Routes } from '@angular/router';
import { authGuard } from './guard/auth.guard';
import { roleGuard } from './guard/role.guard';

export const routes: Routes = [
    {path:'portal',canActivate:[authGuard,roleGuard],data:{roles:['CLIENTE']},loadComponent:()=>import('@pages/portal/portal.component').then(c=>c.PortalComponent)},

    {
        path: 'login', loadComponent: () => import("@pages/login/login.component").then(c => c.LoginComponent)
    },
    {
        path: '', redirectTo: 'dashboard', pathMatch: 'full'
    },
    {
        path: '', loadComponent: () => import("@pages/main/main.component").then(c => c.MainComponent), canActivate: [authGuard], children: [
            {
                path: 'config/temas', canActivate: [roleGuard], data: { roles: ['ADMIN', 'DEV'] },
                loadComponent: () => import('@pages/config/temas.component').then(c => c.TemasComponent)
            },
            {
                path: 'config/textos-pdf', canActivate: [roleGuard], data: { roles: ['ADMIN', 'DEV'] },
                loadComponent: () => import('@pages/config/textos-pdf.component').then(c => c.TextosPdfComponent)
            },
            {
                path: 'dashboard', loadComponent: () => import("@pages/dashboard/dashboard.component").then(c => c.DashboardComponent),
            },
            {
                path: 'agenda', children: [
                    { path: '', loadComponent: () => import("@pages/agenda/agenda.component").then(c => c.AgendaComponent) },
                    { path: 'cadastrar', loadComponent: () => import("@pages/agenda/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                    { path: 'cadastrar/:id', loadComponent: () => import("@pages/agenda/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                    { path: 'detalhes/:id', loadComponent: () => import("@pages/agenda/detalhes/detalhes.component").then(c => c.DetalhesComponent) },
                ]
            },
            {
                path: 'clientes',
                children: [
                    {
                        path: 'cadastrar', canActivate: [roleGuard], data: { roles: ['ADMIN', 'DEV', 'COMERCIAL'] }, loadComponent: () => import('@pages/clientes/cadastrar/cadastrar-cliente.component').then(c => c.CadastrarClienteComponent)
                    },
                    {
                        path: 'cadastrar/:id', canActivate: [roleGuard], data: { roles: ['ADMIN', 'DEV', 'COMERCIAL'] }, loadComponent: () => import('@pages/clientes/cadastrar/cadastrar-cliente.component').then(c => c.CadastrarClienteComponent)
                    },
                    {
                        path: 'listar', loadComponent: () => import('@pages/clientes/listar/listar-clientes.component').then(c => c.ListarClientesComponent)
                    },
                    {
                        path: 'contratos', data: { contratos: true }, loadComponent: () => import('@pages/clientes/listar/listar-clientes.component').then(c => c.ListarClientesComponent)
                    },
                    {
                        path: 'detalhes/:id', data: { tipoPessoa: 'f' }, loadComponent: () => import('@pages/empresas/detalhes/detalhes.component').then(c => c.DetalhesComponent)
                    },
                ]
            },
            {
                path: 'fornecedores',
                children: [
                    { path: '', redirectTo: 'listar', pathMatch: 'full' },
                    { path: 'listar', loadComponent: () => import('@pages/fornecedores/listar/listar-fornecedores.component').then(c => c.ListarFornecedoresComponent) },
                    { path: 'detalhes/:id', data: { readonly: true }, loadComponent: () => import('@pages/fornecedores/cadastrar/cadastrar-fornecedor.component').then(c => c.CadastrarFornecedorComponent) },
                    { path: 'cadastrar', canActivate: [roleGuard], data: { roles: ['ADMIN','DEV','COMERCIAL','USER'] }, loadComponent: () => import('@pages/fornecedores/cadastrar/cadastrar-fornecedor.component').then(c => c.CadastrarFornecedorComponent) },
                    { path: 'cadastrar/:id', canActivate: [roleGuard], data: { roles: ['ADMIN','DEV','COMERCIAL'] }, loadComponent: () => import('@pages/fornecedores/cadastrar/cadastrar-fornecedor.component').then(c => c.CadastrarFornecedorComponent) }
                ]
            },
            {
                path: 'empresas',
                children: [
                    {
                        path: 'detalhes/:id', loadComponent: () => import('@pages/empresas/detalhes/detalhes.component') .then(c => c.DetalhesComponent)
                    },
                    { path: 'listar', redirectTo: '/clientes/listar', pathMatch: 'full' },
                    { path: 'cadastrar', redirectTo: '/clientes/cadastrar', pathMatch: 'full' },
                    { path: 'cadastrar/:id', redirectTo: '/clientes/cadastrar/:id', pathMatch: 'full' }
                ]
            },
            {
                path: 'equipamentos', children: [
                    { path: 'cadastrar', loadComponent: () => import("@pages/empresas/equipamentos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                    { path: 'detalhes/:id', loadComponent: () => import("@pages/empresas/equipamentos/detalhes/detalhes.component").then(c => c.DetalhesComponent) },
                ]
            },
            {
                path: 'manutencao', children: [
                    { path: 'cadastrar', redirectTo: '/ordens-servico/listar', pathMatch: 'full' },
                    { path: 'detalhes/:id', redirectTo: '/ordens-servico/listar', pathMatch: 'full' },
                ]
            },
            {
                path: 'chamados', children: [
                    { path: 'cadastrar', redirectTo:'/401',pathMatch:'full' },
                    { path: 'detalhes/:id', loadComponent: () => import("@pages/empresas/atendimentos/detalhes/detalhes.component").then(c => c.DetalhesComponent) },
                ]
            },
            {
                path: 'ordens-servico', children: [
                    { path: 'listar', loadComponent: () => import("@pages/avulsos/listar/listar.component").then(c => c.ListarComponent) },
                    { path: 'quadro', loadComponent: () => import("@pages/avulsos/quadro/quadro.component").then(c => c.QuadroComponent) },
                    { path: 'cadastrar', loadComponent: () => import("@pages/avulsos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                    { path: 'detalhes/:id', loadComponent: () => import("@pages/avulsos/detalhes/detalhes.component").then(c => c.DetalhesComponent) },
                ]
            },
            {
                path: 'atendimentos', children: [
                    { path: 'cadastrar', redirectTo: '/chamados/cadastrar', pathMatch: 'full' },
                    { path: 'detalhes/:id', redirectTo: '/chamados/detalhes/:id', pathMatch: 'full' },
                ]
            },
            {
                path: 'avulsos', children: [
                    { path: '', redirectTo: '/ordens-servico/listar', pathMatch: 'full' },
                    { path: 'listar', redirectTo: '/ordens-servico/listar', pathMatch: 'full' },
                    { path: 'quadro', redirectTo: '/ordens-servico/quadro', pathMatch: 'full' },
                    { path: 'cadastrar', redirectTo: '/ordens-servico/cadastrar', pathMatch: 'full' },
                    { path: 'detalhes/:id', redirectTo: '/ordens-servico/detalhes/:id', pathMatch: 'full' },
                ]
            },
            {
                path: 'financeiro', canActivate: [roleGuard], data: {roles:['ADMIN','DEV','COMERCIAL']}, children: [
                    {path:'',redirectTo:'receber',pathMatch:'full'},
                    {path:'pagar',data:{tipo:'PAGAR'},loadComponent:()=>import('@pages/financeiro/contas/contas.component').then(c=>c.ContasFinanceiroComponent)},
                    {path:'receber',data:{tipo:'RECEBER'},loadComponent:()=>import('@pages/financeiro/contas/contas.component').then(c=>c.ContasFinanceiroComponent)},
                    {path:'fluxo-caixa',data:{modo:'fluxo'},loadComponent:()=>import('@pages/financeiro/relatorios/relatorios.component').then(c=>c.RelatoriosFinanceiroComponent)},
                    {path:'dre',data:{modo:'dre'},loadComponent:()=>import('@pages/financeiro/relatorios/relatorios.component').then(c=>c.RelatoriosFinanceiroComponent)}
                ]
            },
            {
                path: 'caixa',
                canActivate: [roleGuard],
                data: { roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
                children: [
                    { path: '', redirectTo: 'listar', pathMatch: 'full' },
                    { path: 'historico', loadComponent: () => import("@pages/caixa/historico.component").then(c => c.HistoricoComponent) },
                    { path: 'listar', loadComponent: () => import("@pages/caixa/listar/listar.component").then(c => c.ListarComponent) }
                ]
            },
            {
                path: 'importar-xml', canActivate: [roleGuard], data: { roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
                loadComponent: () => import('@pages/importar-xml/importar-xml.component').then(c => c.ImportarXmlComponent)
            },
            {
                path: 'compras', canActivate: [roleGuard], data: {roles:['ADMIN','DEV','COMERCIAL']}, children: [
                    {path:'',redirectTo:'listar',pathMatch:'full'},
                    {path:'listar',loadComponent:()=>import('@pages/compras/compras.component').then(c=>c.ComprasComponent)},
                    {path:'cadastrar',loadComponent:()=>import('@pages/compras/compra-form.component').then(c=>c.CompraFormComponent)},
                    {path:'detalhes/:id',loadComponent:()=>import('@pages/compras/compras.component').then(c=>c.ComprasComponent)}
                ]
            },
            {
                path: 'produtos',
                canActivate: [roleGuard],
                data: { roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
                children: [
                    { path: 'listar', loadComponent: () => import("@pages/produtos/listar/listar.component").then(c => c.ListarComponent) },
                    { path: 'em-falta', loadComponent: () => import("@pages/produtos/em-falta/em-falta.component").then(c => c.EmFaltaComponent) },
                    { path: 'cadastrar', loadComponent: () => import("@pages/produtos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                    { path: 'cadastrar/:id', redirectTo: 'listar', pathMatch: 'full' },
                    { path: 'codigo/:codigo', loadComponent: () => import("@pages/produtos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                    { path: 'clonar/:origem', loadComponent: () => import("@pages/produtos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                ]
            },
            {
                path: 'servicos',
                canActivate: [roleGuard],
                data: { roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
                children: [
                    { path: 'listar', loadComponent: () => import("@pages/servicos/listar/listar.component").then(c => c.ListarComponent) },
                    { path: 'cadastrar', loadComponent: () => import("@pages/servicos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                    { path: 'cadastrar/:id', redirectTo: 'listar', pathMatch: 'full' },
                    { path: 'codigo/:codigo', loadComponent: () => import("@pages/servicos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                ]
            },
            {
                path: 'comercial',
                canActivate: [roleGuard],
                data: { roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
                children: [
                    { path: 'orcamento', canActivate: [roleGuard], data: { roles: ['ADMIN', 'DEV', 'COMERCIAL'], modo: 'orcamento' }, loadComponent: () => import("@pages/comercial/orcamento/orcamento.component").then(c => c.OrcamentoComponent) },
                    { path: 'pdv', data: { modo: 'pdv' }, loadComponent: () => import("@pages/comercial/orcamento/orcamento.component").then(c => c.OrcamentoComponent) },
                    { path: 'orcamentos/listar', loadComponent: () => import("@pages/comercial/orcamentos/listar/listar.component").then(c => c.ListarComponent) },
                    { path: 'orcamentos/cadastrar', data: { cadastroOrcamento: true, modo: 'orcamento' }, loadComponent: () => import("@pages/comercial/orcamento/orcamento.component").then(c => c.OrcamentoComponent) },
                    { path: 'orcamentos/editar/:id', data: { detalheTipo: 'orcamento', modo: 'orcamento', edicao: true }, loadComponent: () => import("@pages/comercial/orcamento/orcamento.component").then(c => c.OrcamentoComponent) },
                    { path: 'orcamentos/detalhes/:id', data: { readonly: true, detalheTipo: 'orcamento', modo: 'orcamento' }, loadComponent: () => import("@pages/comercial/orcamento/orcamento.component").then(c => c.OrcamentoComponent) },
                    { path: 'vendas/listar', loadComponent: () => import("@pages/comercial/vendas/listar/listar.component").then(c => c.ListarComponent) },
                    { path: 'vendas/editar/:id', data: { detalheTipo: 'venda', modo: 'pdv', edicao: true }, loadComponent: () => import("@pages/comercial/orcamento/orcamento.component").then(c => c.OrcamentoComponent) },
                    { path: 'vendas/detalhes/:id', data: { readonly: true, detalheTipo: 'venda', modo: 'pdv' }, loadComponent: () => import("@pages/comercial/orcamento/orcamento.component").then(c => c.OrcamentoComponent) },
                ]
            },
            {
                path: 'usuarios', children: [
                    { path: 'cadastrar', loadComponent: () => import("@pages/usuarios/cadastrar/cadastrar.component").then(c => c.CadastrarComponent) },
                    { path: 'listar', loadComponent: () => import("@pages/usuarios/listar/listar.component").then(c => c.ListarComponent) },
                ]
            }
        ]
    },
    {
        path: '401', loadComponent: () => import("@pages/errors/unauthorized/unauthorized.component").then(c => c.UnauthorizedComponent)
    },
    {
        path: '404', loadComponent: () => import("@pages/errors/not-found/not-found.component").then(c => c.NotFoundComponent)
    },
    {
        path: '**', redirectTo: '404'
    }
];

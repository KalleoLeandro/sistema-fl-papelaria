import { Routes } from '@angular/router';

export const routes: Routes = [

    {
        path: '', redirectTo: 'dashboard', pathMatch: 'full'
    },
    {
        path: '', loadComponent: () => import("@pages/main/main.component").then(c => c.MainComponent), children: [
            {
                path: 'dashboard', loadComponent: () => import("@pages/dashboard/dashboard.component").then(c => c.DashboardComponent),
            },
            {
                path: 'empresas', children: [
                    { path: 'cadastrar', loadComponent: () => import("@pages/empresas/cadastrar/cadastrar.component").then(c => c.CadastrarComponent)},                   
                    { path: 'cadastrar/:id', loadComponent: () => import("@pages/empresas/cadastrar/cadastrar.component").then(c => c.CadastrarComponent)},
                    { path: 'listar', loadComponent: () => import("@pages/empresas/listar/listar.component").then(c => c.ListarComponent)},                   
                    { path: 'detalhes/:id', loadComponent: () => import("@pages/empresas/detalhes/detalhes.component").then(c => c.DetalhesComponent)},                   
                ]
            },
            {
                path: 'equipamentos', children: [
                    { path: 'cadastrar', loadComponent: () => import("@pages/equipamentos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent)},                   
                    { path: 'detalhes/:id', loadComponent: () => import("@pages/equipamentos/detalhes/detalhes.component").then(c => c.DetalhesComponent)},
                ]
            },
            {
                path: 'manutencao', children: [
                    { path: 'cadastrar/:id', loadComponent: () => import("@pages/manutencao/cadastrar/cadastrar.component").then(c => c.CadastrarComponent)},
                    { path: 'detalhes/:id', loadComponent: () => import("@pages/manutencao/detalhes/detalhes.component").then(c => c.DetalhesComponent)},                   
                ]
            },
             {
                path: 'atendimentos', children: [
                    { path: 'cadastrar', loadComponent: () => import("@pages/atendimentos/cadastrar/cadastrar.component").then(c => c.CadastrarComponent)},
                    { path: 'detalhes/:id', loadComponent: () => import("@pages/atendimentos/detalhes/detalhes.component").then(c => c.DetalhesComponent)},                   
                ]
            }
        ]
    },
];

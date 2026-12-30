export type Role = 'ALUNO' | 'GESTOR';

export interface User {
    id: string;
    name: string;
    email: string;
    role: Role;
    avatar?: string;
}

export interface DadosUsuario {
    id: number;
    nome: string;
    email: string;
    role: Role;
}

export type UserData = DadosUsuario;

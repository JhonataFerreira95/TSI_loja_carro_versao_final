import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Api, Carro, Usuario } from './api';

describe('Api', () => {
  let api: Api;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [Api, provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(Api);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('consulta veículos no endpoint público e devolve a resposta', () => {
    const carros: Carro[] = [{
      id: 1, modelo: 'Corolla', ano: 2025, preco: 150000, status: 'DISPONIVEL',
    }];
    let resposta: Carro[] | undefined;

    api.listarCarros().subscribe(valor => resposta = valor);

    const requisicao = http.expectOne('/carro/listarCarros');
    expect(requisicao.request.method).toBe('GET');
    requisicao.flush(carros);
    expect(resposta).toEqual(carros);
  });

  it('envia credenciais e atualiza o usuário autenticado após login', () => {
    const usuario: Usuario = {
      id: 7, nome: 'Ana', email: 'ana@example.com', papel: 'USER',
    };

    api.login(usuario.email, 'senha-segura').subscribe();

    const requisicao = http.expectOne('/usuario/login');
    expect(requisicao.request.method).toBe('POST');
    expect(requisicao.request.body).toEqual({ email: usuario.email, senha: 'senha-segura' });
    requisicao.flush(usuario);
    expect(api.usuario()).toEqual(usuario);
  });
});

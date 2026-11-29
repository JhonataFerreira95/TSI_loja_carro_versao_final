import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of } from 'rxjs';
import { Api } from '../../core/api';
import { Login } from './login';

describe('Login', () => {
  let api: jasmine.SpyObj<Api>;
  let router: Router;

  beforeEach(() => {
    api = jasmine.createSpyObj<Api>('Api', ['login']);
    TestBed.configureTestingModule({
      imports: [Login],
      providers: [
        provideRouter([]),
        { provide: Api, useValue: api },
      ],
    });
  });

  it('não envia o formulário com e-mail ou senha inválidos', () => {
    const fixture = TestBed.createComponent(Login);

    fixture.componentInstance.entrar();

    expect(fixture.componentInstance.form.invalid).toBeTrue();
    expect(api.login).not.toHaveBeenCalled();
  });

  it('autentica com dados válidos e navega para a página inicial', () => {
    router = TestBed.inject(Router);
    spyOn(router, 'navigate').and.returnValue(Promise.resolve(true));
    api.login.and.returnValue(of({
      id: 2, nome: 'Ana', email: 'ana@example.com', papel: 'USER',
    }));
    const fixture = TestBed.createComponent(Login);
    fixture.componentInstance.form.setValue({ email: 'ana@example.com', senha: 'senha' });

    fixture.componentInstance.entrar();

    expect(api.login).toHaveBeenCalledWith('ana@example.com', 'senha');
    expect(router.navigate).toHaveBeenCalledWith(['/']);
  });
});

import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { Api, Carro } from '../../core/api';
import { TestDrive } from './test-drive';

describe('TestDrive', () => {
  it('cria agendamento para o horário selecionado', () => {
    const carro: Carro = {
      id: 8, modelo: 'Honda Civic', ano: 2025, preco: 145000, status: 'DISPONIVEL',
    };
    const api = jasmine.createSpyObj<Api>(
      'Api', ['buscarCarro', 'horariosDisponiveis', 'criarAgendamento'],
    );
    api.buscarCarro.and.returnValue(of(carro));
    api.horariosDisponiveis.and.returnValue(of(['09:30:00']));
    api.criarAgendamento.and.returnValue(of({
      id: 3, carro, cliente: { id: 1, nome: 'Ana', email: 'ana@example.com', papel: 'USER' },
      dataHora: '2030-01-01T09:30:00', dataCriacao: '2030-01-01T08:00:00',
      status: 'CONFIRMADO',
    }));
    TestBed.configureTestingModule({
      imports: [TestDrive],
      providers: [
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: '8' }) } },
        },
        { provide: Api, useValue: api },
      ],
    });
    const fixture = TestBed.createComponent(TestDrive);
    fixture.detectChanges();
    const componente = fixture.componentInstance;
    componente.horarioSelecionado = '09:30:00';

    componente.agendar();

    expect(api.criarAgendamento).toHaveBeenCalledWith({
      carroId: 8,
      dataHora: `${componente.form.value.data}T09:30:00`,
      observacao: '',
    });
    expect(componente.mensagem).toBe('Test drive agendado com sucesso.');
  });
});

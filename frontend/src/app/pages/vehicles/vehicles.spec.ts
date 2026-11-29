import { TestBed } from '@angular/core/testing';
import { registerLocaleData } from '@angular/common';
import localePt from '@angular/common/locales/pt';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { Api, Carro } from '../../core/api';
import { Vehicles } from './vehicles';

registerLocaleData(localePt, 'pt-BR');

describe('Vehicles', () => {
  it('renderiza os veículos retornados e filtra pelo modelo', () => {
    const carros: Carro[] = [
      { id: 1, modelo: 'Toyota Corolla', ano: 2025, preco: 150000, status: 'DISPONIVEL' },
      { id: 2, modelo: 'Honda Civic', ano: 2024, preco: 140000, status: 'DISPONIVEL' },
    ];
    const api = jasmine.createSpyObj<Api>('Api', ['listarCarros']);
    api.listarCarros.and.returnValue(of(carros));
    TestBed.configureTestingModule({
      imports: [Vehicles],
      providers: [provideRouter([]), { provide: Api, useValue: api }],
    });
    const fixture = TestBed.createComponent(Vehicles);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Toyota Corolla');
    expect(fixture.nativeElement.textContent).toContain('Honda Civic');

    fixture.componentInstance.filtro = 'civic';
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Honda Civic');
    expect(fixture.nativeElement.textContent).not.toContain('Toyota Corolla');
  });
});

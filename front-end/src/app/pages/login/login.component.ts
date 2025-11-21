import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Login } from '@models/login';
import { LoginService } from '@services/login.service';

@Component({
  selector: 'app-login',
  imports: [CommonModule, ReactiveFormsModule, FormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css'
})
export class LoginComponent {
  
  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private loginService = inject(LoginService); 

  ngOnInit(): void {    
    /*this.loginService.validarToken().subscribe({
      next: (res) => {
        if(res === true){
          this.router.navigate(['/home']);
        }
      },      
    })*/
  }

  public loginForm: FormGroup = this.formBuilder.group({
   login: ['',[Validators.required]],
   senha: ['',[Validators.required]]   
  })

  public invalido: boolean = false;

  public change() {
    if (this.loginForm.controls['login'].value != '' || this.loginForm.controls['senha'].value != '') {
      this.invalido = false;
    }
  }

  public logar() {    
    const login: Login = {
      login: this.loginForm.controls['login'].value,
      senha: this.loginForm.controls['senha'].value
    }
     
    this.loginService.validarLogin(this.loginForm).subscribe({
      next: (res) => {        
        sessionStorage.setItem('token', res.token || "");
        sessionStorage.setItem('userName', res.userName || "");
        sessionStorage.setItem('perfil', res.perfil || "");
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        if (err.status === 401) {
          this.loginForm.patchValue({
            login: '',
            senha: ''
          })
          this.invalido = true;
        }
      }
    });
  }
}

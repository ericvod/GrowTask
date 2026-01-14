package com.growtask.bean;

import javax.enterprise.context.RequestScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.inject.Named;

@Named("testBean")
@RequestScoped
public class TestBean {

    public void showMessage() {
        FacesContext context = FacesContext.getCurrentInstance();
        context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                "Sucesso!", "PrimeFaces está funcionando corretamente!"));
    }
}

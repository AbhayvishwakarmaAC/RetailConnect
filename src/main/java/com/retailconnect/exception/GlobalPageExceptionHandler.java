package com.retailconnect.exception;

import org.slf4j.LoggerFactory;

import java.net.URI;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.web.multipart.support.MissingServletRequestPartException;

import org.springframework.web.bind.MissingServletRequestParameterException;

import org.springframework.dao.ConcurrencyFailureException;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.web.multipart.MaxUploadSizeExceededException;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.stereotype.Controller;

import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.ResponseStatus;

import org.springframework.web.servlet.resource.NoResourceFoundException;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.retailconnect.entity.LoginDetails;

import jakarta.servlet.http.HttpServletRequest;

@ControllerAdvice(annotations = Controller.class)
public class GlobalPageExceptionHandler {

    // Duplicate Resource
    @ExceptionHandler(DuplicateResourceException.class)
    public String handleDuplicateResource(
            DuplicateResourceException ex, Model model,
            HttpServletRequest request) {

        model.addAttribute("errorMessage", ex.getMessage());

        String uri = request.getRequestURI();

        if (uri.startsWith("/users/customer/register")) {
            return "auth/register";
        }

        if (uri.startsWith("/users/shopkeeper/register")) {
            return "auth/shopkeeper-register";
        }

        if (uri.startsWith("/admin/create")) {
        	model.addAttribute("adminDTO", new LoginDetails());
            return "admin/create-admin";
        }
        
        return "auth/login";
    }
    

    // Resource Not Found
    @ExceptionHandler(ResourceNotFoundException.class)
    public String handleResourceNotFound(
            ResourceNotFoundException ex, Model model) {

        model.addAttribute("errorMessage", ex.getMessage());

        return "error/404";
    }

    // Business rules: go back to the previous page with the message
    @ExceptionHandler({ BusinessException.class, IllegalStateException.class })
    public String handleBusiness(RuntimeException ex, HttpServletRequest request,
            RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", ex.getMessage());
        return "redirect:" + back(request);
    }

    @ExceptionHandler({ MaxUploadSizeExceededException.class,
            DataIntegrityViolationException.class,
            ConcurrencyFailureException.class })
    public String handleRetryable(Exception ex, HttpServletRequest request,
            RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", "Could not save. Check the file size and values, then try again.");
        return "redirect:" + back(request);
    }

    // only the path of the Referer is used, so we never redirect to another site
    private String back(HttpServletRequest request) {
        try {
            String path = URI.create(request.getHeader("Referer")).getRawPath();
            String context = request.getContextPath();
            return path.startsWith("/") && !path.startsWith("//") ? path.substring(context.length()) : "/";
        } catch (RuntimeException e) {
            return "/";
        }
    }

    // Missing page or file is a 404, not a server error
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNoResource() {
        return "error/404";
    }

    // Empty or wrong form values: go back with a message instead of the 500 page
    @ExceptionHandler({ MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class,
            MethodArgumentTypeMismatchException.class })
    public String handleBadInput(Exception ex, HttpServletRequest request,
            RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", "Some values are missing or invalid. Please check and try again.");
        return "redirect:" + back(request);
    }

    // General Exception
    @ExceptionHandler(Exception.class)
    public String handleGeneralException(
            Exception ex, Model model) {

        LoggerFactory.getLogger(getClass()).error("Unhandled error", ex);

        model.addAttribute(
                "errorMessage",
                "Something went wrong. Please try again later."
        );

        return "error/500";
    }
}
package org.example;

import Entidades.Ejemplar;
import Entidades.Libro;
import Entidades.Prestamo;
import Entidades.Usuario;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public class App {
    private static EntityManagerFactory emf = Persistence.createEntityManagerFactory("bibliopractica");
    private static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        int opcion;

        do {
            System.out.println("""
                    ===== BIBLIOTECA =====
                    1. Registrar libro
                    2. Registrar ejemplar
                    3. Registrar usuario
                    4. Prestar ejemplar
                    5. Devolver ejemplar
                    6. Ver préstamos
                    0. Salir
                    """);

            opcion = sc.nextInt();
            sc.nextLine();

            switch (opcion) {
                case 1 -> registrarLibro();
                case 2 -> registrarEjemplar();
                case 3 -> registrarUsuario();
                case 4 -> prestarEjemplar();
                case 5 -> devolverEjemplar();
                case 6 -> verPrestamos();
                case 0 -> System.out.println("Saliendo del sistema...");
                default -> System.out.println("Opción inválida");
            }
        } while (opcion != 0);

        emf.close();
    }


    // 1 REGISTRAR LIBRO
    private static void registrarLibro() {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        System.out.print("ISBN: ");
        String isbn = sc.nextLine();
        System.out.print("Título: ");
        String titulo = sc.nextLine();
        System.out.print("Autor: ");
        String autor = sc.nextLine();

        Libro libro = new Libro();
        libro.setIsbn(isbn);
        libro.setTitulo(titulo);
        libro.setAutor(autor);

        em.persist(libro);
        em.getTransaction().commit();
        em.close();

        System.out.println("Libro insertado correctamente");
        System.out.println("   ISBN: " + isbn);
        System.out.println("   Título: " + titulo);
        System.out.println("   Autor: " + autor);
    }

    // 2 REGISTRAR EJEMPLAR
    private static void registrarEjemplar() {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        System.out.print("ISBN del libro: ");
        String isbn = sc.nextLine();

        Libro libro = em.find(Libro.class, isbn);
        if (libro == null) {
            System.out.println("Libro no encontrado");
            em.getTransaction().rollback();
            em.close();
            return;
        }

        Ejemplar ej = new Ejemplar();
        ej.setIsbn(libro);
        ej.setEstado("Disponible");

        em.persist(ej);
        em.getTransaction().commit();
        em.close();

        System.out.println("Ejemplar insertado correctamente");
        System.out.println("   Libro ISBN: " + isbn);
        System.out.println("   Estado: Disponible");
    }

    // 3 REGISTRAR USUARIO
    private static void registrarUsuario() {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        System.out.print("DNI: ");
        String dni = sc.nextLine();
        System.out.print("Nombre: ");
        String nombre = sc.nextLine();
        System.out.print("Email: ");
        String email = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();
        System.out.print("Tipo (normal / administrador): ");
        String tipoInput = sc.nextLine().toLowerCase();

        Usuario u = new Usuario();
        u.setDni(dni);
        u.setNombre(nombre);
        u.setEmail(email);
        u.setPassword(password);
        u.setTipo(tipoInput);
        u.setPenalizacionHasta(null);

        em.persist(u);
        em.getTransaction().commit();
        em.close();

        System.out.println("Usuario insertado correctamente");
        System.out.println("   DNI: " + dni);
        System.out.println("   Nombre: " + nombre);
        System.out.println("   Tipo: " + tipoInput);
    }

    // 4 PRESTAR EJEMPLAR
    private static void prestarEjemplar() {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        System.out.print("ID usuario: ");
        int idUsuario = sc.nextInt();
        System.out.print("ID ejemplar: ");
        int idEjemplar = sc.nextInt();

        Usuario u = em.find(Usuario.class, idUsuario);
        Ejemplar e = em.find(Ejemplar.class, idEjemplar);

        if (u == null || e == null) {
            System.out.println("Usuario o ejemplar no encontrado");
            em.getTransaction().rollback();
            em.close();
            return;
        }

        if (u.getPenalizacionHasta() != null && u.getPenalizacionHasta().isAfter(LocalDate.now())) {
            System.out.println("Usuario penalizado hasta: " + u.getPenalizacionHasta());
            em.getTransaction().rollback();
            em.close();
            return;
        }

        Long activos = em.createQuery("SELECT COUNT(p) FROM Prestamo p WHERE p.usuario = :u AND p.fechaDevolucion IS NULL", Long.class).setParameter("u", u).getSingleResult();

        if (activos >= 3) {
            System.out.println("El usuario ya tiene 3 préstamos activos");
            em.getTransaction().rollback();
            em.close();
            return;
        }

        if (!e.getEstado().equals("Disponible")) {
            System.out.println("El ejemplar no está disponible");
            em.getTransaction().rollback();
            em.close();
            return;
        }

        Prestamo p = new Prestamo();
        p.setUsuario(u);
        p.setEjemplar(e);
        p.setFechaInicio(LocalDate.now());

        e.setEstado("Prestado");

        em.persist(p);
        em.getTransaction().commit();
        em.close();

        System.out.println("Préstamo realizado correctamente");
        System.out.println("   Usuario ID: " + idUsuario);
        System.out.println("   Ejemplar ID: " + idEjemplar);
        System.out.println("   Fecha límite: " + LocalDate.now().plusDays(15));
    }

    // 5 DEVOLVER EJEMPLAR
    private static void devolverEjemplar() {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        System.out.print("ID préstamo: ");
        int idPrestamo = sc.nextInt();

        Prestamo p = em.find(Prestamo.class, idPrestamo);

        if (p == null) {
            System.out.println("Préstamo no encontrado");
            em.getTransaction().rollback();
            em.close();
            return;
        }

        p.setFechaDevolucion(LocalDate.now());
        LocalDate limite = p.getFechaInicio().plusDays(15);

        if (p.getFechaDevolucion().isAfter(limite)) {
            Usuario u = p.getUsuario();

            if (u.getPenalizacionHasta() == null || u.getPenalizacionHasta().isBefore(LocalDate.now())) {
                u.setPenalizacionHasta(LocalDate.now().plusDays(15));
            } else {
                u.setPenalizacionHasta(u.getPenalizacionHasta().plusDays(15));
            }
            System.out.println("️Devolución fuera de plazo");
            System.out.println("Penalización hasta: " + u.getPenalizacionHasta());
        } else {
            System.out.println("Devolución dentro de plazo");
        }

        p.getEjemplar().setEstado("Disponible");

        em.getTransaction().commit();
        em.close();

        System.out.println("Ejemplar devuelto correctamente");
    }

    // 6 VER PRÉSTAMOS
    private static void verPrestamos() {
        EntityManager em = emf.createEntityManager();

        System.out.print("ID usuario: ");
        int id = sc.nextInt();

        Usuario u = em.find(Usuario.class, id);

        if (u == null) {
            System.out.println("Usuario no encontrado");
            em.close();
            return;
        }

        List<Prestamo> prestamos;
        if (u.getTipo().equals("administrador")) {
            prestamos = em.createQuery("FROM Prestamo", Prestamo.class).getResultList();
        } else {
            prestamos = em.createQuery("FROM Prestamo p WHERE p.usuario = :u", Prestamo.class).setParameter("u", u).getResultList();
        }

        if (prestamos.isEmpty()) {
            System.out.println("No hay préstamos");
            em.close();
            return;
        }

        System.out.println("> Lista de préstamos:");
        for (Prestamo p : prestamos) {
            System.out.println("------------------------");
            System.out.println("ID préstamo: " + p.getId());
            System.out.println("Usuario ID: " + p.getUsuario().getId());
            System.out.println("Ejemplar ID: " + p.getEjemplar().getId());
            System.out.println("Inicio: " + p.getFechaInicio());
            System.out.println("Devolución: " + (p.getFechaDevolucion() == null ? "NO DEVUELTO" : p.getFechaDevolucion()));
        }
        em.close();
    }
}

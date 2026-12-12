/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.alexu.dhc.Coordinator;

/**
 *
 * @author Mega Store
 */
public class Chunk {
    public final int id;
    public final long start;
    public final long end; // exclusive

    public Chunk(int id, long start, long end) {
        this.id = id;
        this.start = start;
        this.end = end;
    }

    @Override
    public String toString() {
        return "Chunk{id=" + id + ", [" + start + ", " + end + ")}";
    }
}

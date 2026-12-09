package edu.alexu.dhc.network;
import edu.alexu.dhc.protocol.*;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
public class CoordinatorClient implements AutoCloseable {
 private final Socket socket; private final BufferedReader in; private final BufferedWriter out;
 public CoordinatorClient(String host,int port)throws IOException{
  socket=new Socket(host,port); socket.setTcpNoDelay(true);
  in=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
  out=new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(),StandardCharsets.UTF_8));
 }
 public synchronized void send(Message m)throws IOException{
  try{out.write(ProtocolCodec.encode(m));out.newLine();out.flush();}
  catch(Exception e){throw new IOException("Message encoding failed",e);}
 }
 public Message receive()throws IOException{
  String line=in.readLine(); if(line==null)throw new EOFException("Coordinator disconnected");
  try{return ProtocolCodec.decode(line);}catch(Exception e){throw new IOException("Invalid JSON message",e);}
 }
 public void close()throws IOException{socket.close();}
}
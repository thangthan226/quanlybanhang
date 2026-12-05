package vn.edu.hubt.quanao;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.InputStream;
import java.sql.*;
import java.util.*;

public class Main {
    static Properties cfg = new Properties();
    static {
        try (InputStream in = Main.class.getClassLoader().getResourceAsStream("config.properties")) {
            cfg.load(in);
        } catch (Exception e) { throw new RuntimeException("Khong doc duoc config.properties", e); }
    }
    static Connection connect() throws SQLException {
        return DriverManager.getConnection(cfg.getProperty("db.url"), cfg.getProperty("db.user"), cfg.getProperty("db.password"));
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch(Exception ignored) {}
            new Login().setVisible(true);
        });
    }
    static class Login extends JFrame {
        JTextField user = new JTextField("admin",18); JPasswordField pass = new JPasswordField("123456",18);
        Login() {
            setTitle("Đăng nhập - Quản lý cửa hàng quần áo"); setSize(400,240); setLocationRelativeTo(null); setDefaultCloseOperation(EXIT_ON_CLOSE);
            JPanel p=new JPanel(new GridLayout(0,2,8,10)); p.setBorder(BorderFactory.createEmptyBorder(25,25,25,25));
            p.add(new JLabel("Tên đăng nhập")); p.add(user); p.add(new JLabel("Mật khẩu")); p.add(pass);
            JButton b=new JButton("Đăng nhập"); p.add(new JLabel()); p.add(b); add(p); b.addActionListener(e->login()); pass.addActionListener(e->login());
        }
        void login() {
            String sql="SELECT MaNhanVien,HoTen,VaiTro FROM NhanVien WHERE TenDangNhap=? AND MatKhau=? AND TrangThai=1";
            try(Connection c=connect(); PreparedStatement s=c.prepareStatement(sql)) {
                s.setString(1,user.getText().trim()); s.setString(2,new String(pass.getPassword()));
                try(ResultSet r=s.executeQuery()) {
                    if(r.next()){int id=r.getInt(1);String name=r.getString(2),role=r.getString(3);dispose();new Home(id,name,role).setVisible(true);}
                    else JOptionPane.showMessageDialog(this,"Sai tài khoản hoặc mật khẩu.");
                }
            } catch(Exception ex){JOptionPane.showMessageDialog(this,"Lỗi kết nối: "+ex.getMessage());}
        }
    }
    static class Home extends JFrame {
        int employeeId; JTable table; DefaultTableModel model;
        Home(int id,String name,String role) {
            employeeId=id; setTitle("Quản lý cửa hàng quần áo");setSize(1050,620);setLocationRelativeTo(null);setDefaultCloseOperation(EXIT_ON_CLOSE);
            add(new JLabel("  Xin chào "+name+" | Vai trò: "+role),BorderLayout.NORTH);
            model=new DefaultTableModel(new String[]{"Mã","Tên sản phẩm","Danh mục","Thương hiệu","Size","Màu","Giá nhập","Giá bán","Tồn kho"},0){public boolean isCellEditable(int r,int c){return false;}};
            table=new JTable(model);add(new JScrollPane(table),BorderLayout.CENTER);
            JPanel buttons=new JPanel(); JButton add=new JButton("Thêm"),edit=new JButton("Sửa"),del=new JButton("Xóa"),refresh=new JButton("Làm mới");
            buttons.add(add);buttons.add(edit);buttons.add(del);buttons.add(refresh);add(buttons,BorderLayout.SOUTH);
            add.addActionListener(e->form(null));edit.addActionListener(e->{int row=table.getSelectedRow();if(row<0)msg("Chọn sản phẩm trước.");else form((int)model.getValueAt(row,0));});
            del.addActionListener(e->delete());refresh.addActionListener(e->load());load();
        }
        void msg(String s){JOptionPane.showMessageDialog(this,s);}
        Map<Integer,String> categories() throws SQLException {
            Map<Integer,String> m=new LinkedHashMap<>();try(Connection c=connect();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT MaDanhMuc,TenDanhMuc FROM DanhMuc ORDER BY MaDanhMuc")){while(r.next())m.put(r.getInt(1),r.getString(2));}return m;
        }
        void load() {
            try {model.setRowCount(0);Map<Integer,String> cats=categories();
                try(Connection c=connect();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM SanPham ORDER BY MaSanPham DESC")){
                    while(r.next())model.addRow(new Object[]{r.getInt("MaSanPham"),r.getString("TenSanPham"),cats.get(r.getInt("MaDanhMuc")),r.getString("ThuongHieu"),r.getString("Size"),r.getString("MauSac"),r.getBigDecimal("GiaNhap"),r.getBigDecimal("GiaBan"),r.getInt("SoLuongTon")});
                }
            } catch(Exception ex){msg("Không tải được dữ liệu: "+ex.getMessage());}
        }
        void form(Integer id) {
            JTextField name=new JTextField(),brand=new JTextField(),size=new JTextField(),color=new JTextField(),cost=new JTextField("0"),price=new JTextField("0"),stock=new JTextField("0");
            JComboBox<String> cat=new JComboBox<>(); Map<Integer,String> cats;
            try {cats=categories();for(String v:cats.values())cat.addItem(v);}catch(Exception ex){msg(ex.getMessage());return;}
            if(id!=null) try(Connection c=connect();PreparedStatement s=c.prepareStatement("SELECT * FROM SanPham WHERE MaSanPham=?")) {
                s.setInt(1,id);try(ResultSet r=s.executeQuery()){if(r.next()){name.setText(r.getString("TenSanPham"));brand.setText(r.getString("ThuongHieu"));size.setText(r.getString("Size"));color.setText(r.getString("MauSac"));cost.setText(r.getString("GiaNhap"));price.setText(r.getString("GiaBan"));stock.setText(r.getString("SoLuongTon"));int ix=0;for(Integer k:cats.keySet()){if(k==r.getInt("MaDanhMuc"))break;ix++;}cat.setSelectedIndex(ix);}}
            }catch(Exception ex){msg(ex.getMessage());return;}
            JPanel p=new JPanel(new GridLayout(0,2,6,6));
            String[] labels={"Tên sản phẩm","Danh mục","Thương hiệu","Size","Màu sắc","Giá nhập","Giá bán","Số lượng tồn"};
            JComponent[] fields={name,cat,brand,size,color,cost,price,stock};
            for(int i=0;i<labels.length;i++){p.add(new JLabel(labels[i]));p.add(fields[i]);}
            if(JOptionPane.showConfirmDialog(this,p,id==null?"Thêm sản phẩm":"Sửa sản phẩm",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION)return;
            try {
                if(name.getText().trim().isEmpty())throw new IllegalArgumentException("Tên sản phẩm không được trống.");
                int categoryId=(int)cats.keySet().toArray()[cat.getSelectedIndex()];
                double cst=Double.parseDouble(cost.getText().trim()),pr=Double.parseDouble(price.getText().trim());int qty=Integer.parseInt(stock.getText().trim());
                if(cst<0||pr<0||qty<0)throw new IllegalArgumentException("Giá và tồn kho không được âm.");
                String sql=id==null?"INSERT INTO SanPham(TenSanPham,MaDanhMuc,ThuongHieu,Size,MauSac,GiaNhap,GiaBan,SoLuongTon) VALUES(?,?,?,?,?,?,?,?)":"UPDATE SanPham SET TenSanPham=?,MaDanhMuc=?,ThuongHieu=?,Size=?,MauSac=?,GiaNhap=?,GiaBan=?,SoLuongTon=? WHERE MaSanPham=?";
                try(Connection c=connect();PreparedStatement s=c.prepareStatement(sql)){
                    s.setString(1,name.getText().trim());s.setInt(2,categoryId);s.setString(3,brand.getText().trim());s.setString(4,size.getText().trim());s.setString(5,color.getText().trim());s.setDouble(6,cst);s.setDouble(7,pr);s.setInt(8,qty);if(id!=null)s.setInt(9,id);s.executeUpdate();
                }load();
            }catch(NumberFormatException ex){msg("Giá và số lượng phải là số.");}catch(Exception ex){msg("Không lưu được: "+ex.getMessage());}
        }
        void delete() {
            int row=table.getSelectedRow();if(row<0){msg("Chọn sản phẩm cần xóa.");return;}
            int id=(int)model.getValueAt(row,0);
            if(JOptionPane.showConfirmDialog(this,"Xóa sản phẩm đã chọn?","Xác nhận",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            try(Connection c=connect();PreparedStatement s=c.prepareStatement("DELETE FROM SanPham WHERE MaSanPham=?")){s.setInt(1,id);s.executeUpdate();load();}
            catch(Exception ex){msg("Không xóa được. Có thể sản phẩm đã được dùng trong hóa đơn. "+ex.getMessage());}
        }
    }
}

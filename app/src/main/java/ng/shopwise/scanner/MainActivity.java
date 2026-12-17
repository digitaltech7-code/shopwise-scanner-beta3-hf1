package ng.shopwise.scanner;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import android.text.InputType;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import org.json.JSONObject;
import org.json.JSONException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** SHOPWISE Scanner Beta 1. Native TC21 client. Server API must be installed separately. */
public class MainActivity extends Activity {
    public static final String SCAN_ACTION = "ng.shopwise.scanner.SCAN";
    private static final String API_BASE = "https://erp.shopwise.ng/shopwise_scanner/scanner_api";
    private EditText emailInput, passwordInput, barcodeInput;
    private TextView status, productCard, authLabel;
    private LinearLayout root;
    private ScrollView pageScroll;
    private String bearerToken = null;
    private String lastBarcode = "";

    @Override public void onCreate(Bundle state) { super.onCreate(state); buildLogin(); handleScan(getIntent()); }
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); handleScan(intent); }

    private void buildLogin() {
        root = page();
        brand(root);
        addText(root,"Staff sign in",23,Color.rgb(35,39,42),true);
        addText(root,"Use your existing Shopwise Perfex staff email and password.",14,Color.DKGRAY,false);
        emailInput = field("Staff email", InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        passwordInput = field("Password", InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(emailInput); root.addView(passwordInput);
        Button login = button("SIGN IN",true); root.addView(login); login.setOnClickListener(v -> login());
        status = message("Not signed in. Your ERP password is sent only over HTTPS to the Shopwise server."); root.addView(status);
        footer(root); setContentView(pageScroll);
    }

    private void buildHome() {
        root = page(); brand(root);
        LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
        authLabel = new TextView(this); authLabel.setText("Authenticated Shopwise staff session"); authLabel.setTextColor(Color.rgb(25,120,70)); authLabel.setTextSize(12); row.addView(authLabel,new LinearLayout.LayoutParams(0,-2,1));
        Button logout=button("SIGN OUT",false); row.addView(logout); logout.setOnClickListener(v->{
            String oldToken=bearerToken;
            bearerToken=null;
            if(oldToken!=null) new Thread(()->{try{request("POST",API_BASE+"/logout",oldToken,new JSONObject());}catch(Exception ignored){}}).start();
            buildLogin();
        }); root.addView(row);
        addText(root,"Product lookup",22,Color.rgb(35,39,42),true);
        addText(root,"Scan with the Zebra trigger or enter a barcode / item code.",14,Color.DKGRAY,false);
        barcodeInput=field("Barcode / item code",InputType.TYPE_CLASS_TEXT); root.addView(barcodeInput);
        Button lookup=button("LOOK UP PRODUCT",true); root.addView(lookup); lookup.setOnClickListener(v->lookupProduct());
        productCard=message("No product selected."); LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(12);root.addView(productCard,cp);
        addFeature("PRICE MANAGEMENT","Beta 1 interface reserved. Live price changes remain disabled until the ERP bridge enforces the existing item-edit permission and writes an audit record.");
        addFeature("STOCK COUNT","Count capture and submission are staged for the server-side stock-count workflow. No direct stock table updates are made by this app.");
        addFeature("RECEIVING VOUCHERS","Receiving voucher selection and scanned quantity capture require the server bridge. Scanning alone never posts stock.");
        status=message("Connected session. Product lookup requires the matching Scanner API bridge on erp.shopwise.ng.");root.addView(status);
        footer(root);setContentView(pageScroll);
    }

    private void login() {
        final String user=emailInput.getText().toString().trim(); final String pass=passwordInput.getText().toString();
        if(user.isEmpty()||pass.isEmpty()){status.setText("Enter your staff email/username and password.");return;}
        setStatus("Signing in…");
        new Thread(()->{try{
            JSONObject body=new JSONObject();body.put("username",user);body.put("password",pass);body.put("device_id","ZEBRA-TC21");body.put("device_model","TC21");body.put("android_version","11");body.put("datawedge_version","11.3.28");
            JSONObject response=request("POST",API_BASE+"/session",null,body);
            String token=response.optString("token",""); if(token.isEmpty()) throw new Exception("The server response did not contain a session token.");
            bearerToken=token;runOnUiThread(this::buildHome);
        }catch(Exception e){setStatus("Sign-in unavailable: "+safe(e.getMessage())+"\nConfirm the Scanner API bridge is installed and reachable. Existing Perfex login has not been modified.");}}).start();
    }

    private void lookupProduct(){
        final String code=barcodeInput.getText().toString().trim();if(code.isEmpty()){setStatus("Scan or enter a barcode first.");return;} if(bearerToken==null){setStatus("Please sign in again.");return;}
        setStatus("Looking up product…");
        new Thread(()->{try{
            JSONObject result=request("GET",API_BASE+"/item/"+java.net.URLEncoder.encode(code,"UTF-8"),bearerToken,null);
            JSONObject item = result.optJSONObject("item");
            if (item == null) throw new Exception(result.optString("message", "Unexpected product response from Shopwise ERP."));
            StringBuilder b=new StringBuilder();
            b.append(item.optString("description","Product")).append("\\n\\n");
            b.append("Item code: ").append(item.optString("commodity_code","—")).append("\\n");
            b.append("Barcode: ").append(item.optString("commodity_barcode",code)).append("\\n");
            b.append("Selling price: ₦").append(item.optString("rate","—")).append("\\n");
            b.append("Unit: ").append(item.optString("unit","—")).append("\\n");
            b.append("Purchase price (read only): ₦").append(item.optString("purchase_price","—")).append("\\n\\n");
            b.append("WAREHOUSE STOCK\\n");
            org.json.JSONArray stock = result.optJSONArray("warehouse_stock");
            if (stock == null || stock.length() == 0) {
                b.append("No warehouse balances available for your assigned warehouses.");
            } else {
                for (int i=0; i<stock.length(); i++) {
                    JSONObject warehouse = stock.optJSONObject(i);
                    if (warehouse != null) {
                        b.append(warehouse.optString("warehouse_name","Warehouse"))
                         .append(": ")
                         .append(warehouse.optString("quantity","0"))
                         .append("\\n");
                    }
                }
            }
            runOnUiThread(()->{productCard.setText(b.toString());setStatus("Product retrieved from Shopwise ERP.");});
        }catch(Exception e){setStatus("Product lookup failed: "+safe(e.getMessage()));}}).start();
    }

    private JSONObject request(String method,String url,String token,JSONObject body)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setRequestMethod(method);c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("Accept","application/json");
        if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
        if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");try(OutputStream os=c.getOutputStream()){os.write(body.toString().getBytes(StandardCharsets.UTF_8));}}
        int code=c.getResponseCode();java.io.InputStream stream=(code>=200&&code<300)?c.getInputStream():c.getErrorStream();StringBuilder out=new StringBuilder();
        try(BufferedReader br=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){String line;while((line=br.readLine())!=null)out.append(line);}
        c.disconnect();JSONObject json=new JSONObject(out.toString());if(code<200||code>=300)throw new Exception(json.optString("message","HTTP "+code));return json;
    }

    private void handleScan(Intent intent){if(intent==null)return;String action=intent.getAction();if(SCAN_ACTION.equals(action)||"com.symbol.datawedge.data".equals(action)){
        String data=intent.getStringExtra("com.symbol.datawedge.data_string");if(data==null)data=intent.getStringExtra("barcode");if(data!=null&&!data.trim().isEmpty()){
            lastBarcode=data.trim();if(barcodeInput!=null){barcodeInput.setText(lastBarcode);barcodeInput.setSelection(lastBarcode.length());if(bearerToken!=null)lookupProduct();else if(status!=null)status.setText("Scanned "+lastBarcode+". Sign in to retrieve product details.");}
        }
    }}
    private LinearLayout page(){pageScroll=new ScrollView(this);pageScroll.setFillViewport(true);LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(18),dp(18),dp(18),dp(24));l.setBackgroundColor(Color.rgb(247,248,249));pageScroll.addView(l,new ScrollView.LayoutParams(-1,-2));return l;}
    private void brand(LinearLayout l){addText(l,"SHOPWISE",28,Color.rgb(167,25,32),true);addText(l,"INVENTORY SCANNER  •  ZEBRA TC21",11,Color.DKGRAY,true);}
    private void addText(LinearLayout l,String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(7),0,dp(7));l.addView(t);}
    private EditText field(String hint,int type){EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(16);e.setHint(hint);e.setInputType(type);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(54));p.topMargin=dp(9);e.setLayoutParams(p);return e;}
    private TextView message(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.rgb(65,75,80));t.setTextSize(14);t.setPadding(dp(13),dp(14),dp(13),dp(14));t.setBackground(panel());return t;}
    private void addFeature(String title,String desc){LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(12),dp(14),dp(12));card.setBackground(panel());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(11);root.addView(card,p);addText(card,title,12,Color.rgb(167,25,32),true);addText(card,desc,13,Color.DKGRAY,false);}
    private Button button(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setTextSize(13);b.setAllCaps(false);b.setTextColor(primary?Color.WHITE:Color.rgb(167,25,32));b.setBackgroundColor(primary?Color.rgb(167,25,32):Color.WHITE);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(50));p.topMargin=dp(10);b.setLayoutParams(p);return b;}
    private GradientDrawable panel(){GradientDrawable d=new GradientDrawable();d.setColor(Color.WHITE);d.setCornerRadius(dp(12));d.setStroke(dp(1),Color.rgb(228,231,234));return d;}
    private void footer(LinearLayout l){addText(l,"SHOPWISE GLOBAL LIMITED  •  erp.shopwise.ng",10,Color.GRAY,false);}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private void setStatus(String s){runOnUiThread(()->{if(status!=null)status.setText(s);});}
    private String safe(String s){return s==null?"Unknown error":s;}
}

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
import org.json.JSONArray;
import org.json.JSONException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

/** SHOPWISE Scanner consolidated client for Zebra TC21 / DataWedge 11.3.28. */
public class MainActivity extends Activity {
    public static final String SCAN_ACTION = "ng.shopwise.scanner.SCAN";
    private static final String API = "https://erp.shopwise.ng/shopwise_scanner/scanner_api";
    private String token;
    private String currentPage = "home";
    private boolean autoQueueLookup = false;
    private JSONObject selectedItem;
    private JSONObject selectedLookup;
    private JSONArray warehouses = new JSONArray();
    private JSONArray storeOrders = new JSONArray();
    private JSONArray receiptOrderLines = new JSONArray();
    private final ArrayList<JSONObject> lookupLines = new ArrayList<>();
    private final ArrayList<JSONObject> countLines = new ArrayList<>();
    private final ArrayList<JSONObject> receiptLines = new ArrayList<>();
    private LinearLayout root;
    private ScrollView scroll;
    private TextView status, itemResult, batchSummary;
    private EditText email, password, barcode, price, priceReason, countQty, countReason;
    private EditText sourceOrderId, vendorId, invoiceNo, receiveQty, receiveOrdered, receivePrice;
    private Spinner countWarehouse, receiveWarehouse, receiveOrderLineSpinner, receiveOrderSpinner;

    @Override public void onCreate(Bundle b) { super.onCreate(b); buildLogin(); handleScan(getIntent()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); handleScan(i); }

    private void buildLogin() {
        root=page(); brand(root); title(root,"Staff sign in");
        text(root,"Use your existing Shopwise staff email and password.",14,Color.DKGRAY,false);
        email=field("Staff email",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        password=field("Password",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(email);root.addView(password);
        Button b=button("SIGN IN",true);root.addView(b);b.setOnClickListener(v->login());
        status=message("Sign in using your existing Shopwise staff account.");root.addView(status);footer(root);show();
    }

    private void buildHome() {
        currentPage="home";root=page();brand(root);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        TextView who=new TextView(this);who.setText("Authenticated Shopwise session");who.setTextColor(Color.rgb(28,120,70));who.setTextSize(12);top.addView(who,new LinearLayout.LayoutParams(0,-2,1));
        Button out=smallButton("SIGN OUT");top.addView(out);out.setOnClickListener(v->logout());root.addView(top);
        title(root,"Scanner workspace");text(root,"Choose a workflow. Use the Zebra scan trigger to capture product barcodes.",14,Color.DKGRAY,false);
        featureButton("INVENTORY LOOKUP","Scan and view product details and warehouse balances",()->showLookup());
        featureButton("PRICE MANAGEMENT","Review and update selling prices with a reason",()->showPrice());
        featureButton("STOCK COUNT","Capture physical quantities and submit a count document",()->showCount());
        featureButton("RECEIVING VOUCHERS","Select an approved Store Order and capture received items",()->showReceiving());
        status=message("Ready. Scanned items are submitted to the ERP only when you choose Submit.");root.addView(status);footer(root);show();
        loadReferenceData();
    }

    private void showLookup(){currentPage="lookup";root=page();navHeader("Inventory Lookup");
        barcode=field("Scan barcode or enter item code",InputType.TYPE_CLASS_TEXT);root.addView(barcode);
        Button go=button("LOOK UP ITEM",true);root.addView(go);go.setOnClickListener(v->lookup());
        itemResult=message("No item selected.");root.addView(itemResult);
        Button add=button("ADD SCANNED ITEM TO BATCH",true);root.addView(add);add.setOnClickListener(v->addLookupLine());
        batchSummary=message("No scanned items queued.");root.addView(batchSummary);
        Button submit=button("SUBMIT SCANNED ITEMS TO ERP",true);root.addView(submit);submit.setOnClickListener(v->submitLookupBatch());
        status=message("Scans are queued on this device until you submit the batch.");root.addView(status);footer(root);show();
    }

    private void showPrice(){currentPage="price";root=page();navHeader("Price Management");
        barcode=field("Scan barcode or enter item code",InputType.TYPE_CLASS_TEXT);root.addView(barcode);
        Button go=button("FIND ITEM",true);root.addView(go);go.setOnClickListener(v->lookup());
        itemResult=message("Find an item to view its current selling price.");root.addView(itemResult);
        price=field("New selling price (NGN)",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);root.addView(price);
        priceReason=field("Reason for price change (required)",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);root.addView(priceReason);
        Button save=button("UPDATE SELLING PRICE",true);root.addView(save);save.setOnClickListener(v->updatePrice());
        status=message("Price changes require Inventory item-edit permission.");root.addView(status);footer(root);show();
    }

    private void showCount(){currentPage="count";root=page();navHeader("Stock Count");
        text(root,"Select the warehouse, scan each item and enter its physical quantity. Submission creates an Inventory stock-count document; it does not adjust stock balances.",13,Color.DKGRAY,false);
        countWarehouse=warehouseSpinner();root.addView(countWarehouse);
        barcode=field("Scan barcode or item code",InputType.TYPE_CLASS_TEXT);root.addView(barcode);
        Button find=button("LOOK UP SCANNED ITEM",true);root.addView(find);find.setOnClickListener(v->lookup());
        itemResult=message("No item selected.");root.addView(itemResult);
        countQty=field("Physical counted quantity",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);root.addView(countQty);
        countReason=field("Count note (optional)",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);root.addView(countReason);
        Button add=button("ADD TO COUNT",true);root.addView(add);add.setOnClickListener(v->addCountLine());
        batchSummary=message("No count lines added.");root.addView(batchSummary);
        Button submit=button("SUBMIT STOCK COUNT",true);root.addView(submit);submit.setOnClickListener(v->submitCount());
        status=message("Count lines remain pending on this device until submitted.");root.addView(status);footer(root);show();
    }

    private void showReceiving(){currentPage="receiving";root=page();navHeader("Receiving Vouchers");
        text(root,"A Receiving Voucher must reference an approved Store Order and a vendor invoice. Inventory validates unit conversion and approval rules.",13,Color.DKGRAY,false);
        receiveOrderSpinner=storeOrderSpinner();root.addView(receiveOrderSpinner);
        Button loadOrder=button("LOAD APPROVED STORE ORDER LINES",true);root.addView(loadOrder);loadOrder.setOnClickListener(v->loadOrderLines());
        receiveOrderLineSpinner=new Spinner(this);root.addView(receiveOrderLineSpinner);
        vendorId=field("Vendor ID (resolved from Store Order)",InputType.TYPE_CLASS_NUMBER);vendorId.setEnabled(false);root.addView(vendorId);
        invoiceNo=field("Vendor invoice number",InputType.TYPE_CLASS_TEXT);root.addView(invoiceNo);
        receiveWarehouse=warehouseSpinner();root.addView(receiveWarehouse);
        barcode=field("Scan barcode or item code",InputType.TYPE_CLASS_TEXT);root.addView(barcode);
        Button find=button("LOOK UP RECEIVED ITEM",true);root.addView(find);find.setOnClickListener(v->lookup());
        itemResult=message("No item selected.");root.addView(itemResult);
        receiveQty=field("Received quantity",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);root.addView(receiveQty);
        receiveOrdered=field("Original ordered quantity (read only)",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);receiveOrdered.setEnabled(false);root.addView(receiveOrdered);
        receivePrice=field("Store Order unit price (NGN)",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);receivePrice.setEnabled(false);root.addView(receivePrice);
        Button add=button("ADD RECEIVING LINE",true);root.addView(add);add.setOnClickListener(v->addReceiptLine());
        batchSummary=message("No receiving lines added.");root.addView(batchSummary);
        Button submit=button("CREATE RECEIVING VOUCHER",true);root.addView(submit);submit.setOnClickListener(v->submitReceiving());
        status=message("Voucher creation uses the existing Inventory receiving workflow.");root.addView(status);footer(root);show();
    }

    private void login(){String u=email.getText().toString().trim(),p=password.getText().toString();if(u.isEmpty()||p.isEmpty()){setStatus("Enter your staff email and password.");return;}setStatus("Signing in…");new Thread(()->{try{JSONObject b=new JSONObject();b.put("username",u);b.put("password",p);b.put("device_id","ZEBRA-TC21");b.put("device_model","TC21");b.put("android_version","11");b.put("datawedge_version","11.3.28");JSONObject r=request("POST","/session",null,b);token=r.optString("token","");if(token.isEmpty())throw new Exception("ERP did not return a session token.");runOnUiThread(this::buildHome);}catch(Exception e){setStatus("Sign-in failed: "+safe(e.getMessage()));}}).start();}
    private void logout(){String t=token;token=null;lookupLines.clear();countLines.clear();receiptLines.clear();new Thread(()->{try{request("POST","/logout",t,new JSONObject());}catch(Exception ignored){}}).start();buildLogin();}

    private void lookup(){String code=barcode==null?"":barcode.getText().toString().trim();selectedItem=null;selectedLookup=null;if(code.isEmpty()){setStatus("Scan or enter an item code first.");return;}setStatus("Looking up item…");new Thread(()->{try{JSONObject r=request("GET","/item/"+URLEncoder.encode(code,"UTF-8"),token,null);JSONObject item=r.optJSONObject("item");if(item==null)throw new Exception(r.optString("message","Item was not returned."));selectedItem=item;selectedLookup=r;StringBuilder b=new StringBuilder();b.append(item.optString("description","Item")).append("\nCode: ").append(item.optString("commodity_code","—")).append("\nBarcode: ").append(item.optString("commodity_barcode",code)).append("\nSelling price: ₦").append(item.optString("rate","0")).append("\nPurchase price (read only): ₦").append(item.optString("purchase_price","—")).append("\nUnit ID: ").append(item.optString("unit_id","—")).append("\n\nWAREHOUSE STOCK\n");JSONArray a=r.optJSONArray("warehouse_stock");if(a!=null)for(int i=0;i<a.length();i++){JSONObject w=a.optJSONObject(i);if(w!=null)b.append(w.optString("warehouse_name","Warehouse")).append(": ").append(w.optString("quantity","0")).append("\n");}runOnUiThread(()->{if(itemResult!=null)itemResult.setText(b.toString());if(price!=null)price.setText(item.optString("rate",""));if(receivePrice!=null)receivePrice.setText(item.optString("purchase_price","0"));setStatus("Item found.");if(autoQueueLookup&&"lookup".equals(currentPage)){autoQueueLookup=false;addLookupLine();}});}catch(Exception e){setStatus("Lookup failed: "+safe(e.getMessage()));}}).start();}

    private void updatePrice(){if(selectedItem==null){setStatus("Find an item first.");return;}String v=price.getText().toString().trim(),reason=priceReason.getText().toString().trim();if(v.isEmpty()||reason.length()<5){setStatus("Enter a valid price and a reason of at least 5 characters.");return;}setStatus("Updating price…");new Thread(()->{try{JSONObject b=new JSONObject();b.put("rate",Double.parseDouble(v));b.put("reason",reason);JSONObject r=request("POST","/update_price/"+selectedItem.optInt("id"),token,b);setStatus(r.optString("message","Price updated."));}catch(Exception e){setStatus("Price update failed: "+safe(e.getMessage()));}}).start();}

    private void addLookupLine(){if(selectedItem==null){setStatus("Look up an item first.");return;}try{JSONObject line=new JSONObject();line.put("item_id",selectedItem.optInt("id"));line.put("barcode",selectedItem.optString("commodity_barcode",barcode.getText().toString().trim()));line.put("quantity",1);accumulate(lookupLines,line,"quantity","item_id");updateBatch("Lookup submission",lookupLines);setStatus("Item added to the submission batch.");}catch(Exception e){setStatus(safe(e.getMessage()));}}
    private void submitLookupBatch(){if(lookupLines.isEmpty()){setStatus("Scan and add at least one item first.");return;}setStatus("Submitting scanned items to ERP…");new Thread(()->{try{JSONObject b=new JSONObject();b.put("workflow","Inventory Lookup");b.put("lines",array(lookupLines));JSONObject r=request("POST","/scan_batch",token,b);lookupLines.clear();runOnUiThread(()->{updateBatch("Lookup submission",lookupLines);setStatus(r.optString("message","Batch submitted.")+" Reference: "+r.optString("batch_reference",""));});}catch(Exception e){setStatus("Batch submission failed: "+safe(e.getMessage()));}}).start();}

    private void addCountLine(){if(selectedItem==null){setStatus("Look up an item first.");return;}String q=countQty.getText().toString().trim();if(q.isEmpty()||!number(q)){setStatus("Enter a valid physical quantity.");return;}try{JSONObject line=new JSONObject();line.put("item_id",selectedItem.optInt("id"));line.put("counted_quantity",Double.parseDouble(q));line.put("reason",countReason.getText().toString().trim());accumulate(countLines,line,"counted_quantity","item_id");updateBatch("Stock count",countLines);countQty.setText("");countReason.setText("");setStatus("Item added to stock count.");}catch(Exception e){setStatus(safe(e.getMessage()));}}
    private void submitCount(){if(countLines.isEmpty()){setStatus("Add at least one item to the count.");return;}int wid=selectedWarehouse(countWarehouse);if(wid<=0){setStatus("Select an assigned warehouse.");return;}setStatus("Submitting stock count…");new Thread(()->{try{JSONObject b=new JSONObject();b.put("warehouse_id",wid);b.put("description","SHOPWISE Zebra Scanner stock count");b.put("lines",array(countLines));JSONObject r=request("POST","/stock_count",token,b);countLines.clear();runOnUiThread(()->{updateBatch("Stock count",countLines);setStatus(r.optString("message","Stock count submitted.")+" Reference: "+r.optString("stock_take_code",""));});}catch(Exception e){setStatus("Stock count submission failed: "+safe(e.getMessage()));}}).start();}

    private void loadOrderLines(){JSONObject selected=storeOrders==null?null:storeOrders.optJSONObject(receiveOrderSpinner.getSelectedItemPosition());if(selected==null){setStatus("No approved Store Order is selected. Refresh the screen after checking Buying approvals.");return;}String so=String.valueOf(selected.optInt("id"));setStatus("Loading approved Store Order lines…");new Thread(()->{try{JSONObject r=request("GET","/store_order_details/"+so,token,null);receiptOrderLines=r.optJSONArray("lines");int resolvedVendor=r.optInt("vendor_id");runOnUiThread(()->{vendorId.setText(String.valueOf(resolvedVendor));ArrayList<String> labels=new ArrayList<>();if(receiptOrderLines!=null)for(int i=0;i<receiptOrderLines.length();i++){JSONObject line=receiptOrderLines.optJSONObject(i);if(line!=null)labels.add("Line "+line.optInt("line_id")+" • "+line.optString("description")+" • Remaining "+line.optString("remaining_quantity"));}if(labels.isEmpty())labels.add("No outstanding lines");ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);receiveOrderLineSpinner.setAdapter(a);setStatus("Store Order loaded. Scan an item belonging to one of the outstanding lines.");});}catch(Exception e){setStatus("Could not load Store Order: "+safe(e.getMessage()));}}).start();}
    private void addReceiptLine(){if(selectedItem==null){setStatus("Look up an item first.");return;}if(receiptOrderLines==null||receiptOrderLines.length()==0){setStatus("Load an approved Store Order before adding receiving lines.");return;}JSONObject sourceLine=receiptOrderLines.optJSONObject(receiveOrderLineSpinner.getSelectedItemPosition());if(sourceLine==null||sourceLine.optInt("item_id")!=selectedItem.optInt("id")){setStatus("The scanned item does not match the selected Store Order line.");return;}String q=receiveQty.getText().toString().trim();double remaining=sourceLine.optDouble("remaining_quantity",0);if(!number(q)||Double.parseDouble(q)<=0||Double.parseDouble(q)>remaining+0.000001){setStatus("Received quantity must be positive and cannot exceed remaining Store Order quantity ("+remaining+").");return;}try{JSONObject line=new JSONObject();line.put("store_order_line_id",sourceLine.optInt("line_id"));line.put("item_id",sourceLine.optInt("item_id"));line.put("unit_id",sourceLine.optInt("unit_id"));line.put("quantity",Double.parseDouble(q));line.put("unit_price",sourceLine.optDouble("unit_price"));line.put("conversion_multiplier",sourceLine.optDouble("conversion_multiplier"));accumulate(receiptLines,line,"quantity","store_order_line_id");updateBatch("Receiving",receiptLines);receiveQty.setText("");receiveOrdered.setText(String.valueOf(sourceLine.optDouble("ordered_quantity")));receivePrice.setText(String.valueOf(sourceLine.optDouble("unit_price")));setStatus("Receiving line added against the selected Store Order line.");}catch(Exception e){setStatus(safe(e.getMessage()));}}
    private void submitReceiving(){if(receiptLines.isEmpty()){setStatus("Add at least one receiving line.");return;}JSONObject selectedOrder=storeOrders==null?null:storeOrders.optJSONObject(receiveOrderSpinner.getSelectedItemPosition());String so=selectedOrder==null?"":String.valueOf(selectedOrder.optInt("id")),vendor=vendorId.getText().toString().trim(),inv=invoiceNo.getText().toString().trim();int wid=selectedWarehouse(receiveWarehouse);if(!number(so)||!number(vendor)||inv.isEmpty()||wid<=0){setStatus("Select an approved Store Order, invoice number and warehouse.");return;}setStatus("Creating Receiving Voucher…");new Thread(()->{try{JSONObject b=new JSONObject();b.put("store_order_id",Integer.parseInt(so));b.put("vendor_id",Integer.parseInt(vendor));b.put("invoice_no",inv);b.put("warehouse_id",wid);b.put("lines",array(receiptLines));b.put("description","Created from SHOPWISE Zebra Scanner");JSONObject r=request("POST","/receiving",token,b);receiptLines.clear();runOnUiThread(()->{updateBatch("Receiving",receiptLines);setStatus(r.optString("message","Receiving Voucher created.")+" ID: "+r.optString("goods_receipt_id",""));});}catch(Exception e){setStatus("Receiving submission failed: "+safe(e.getMessage()));}}).start();}

    private void loadReferenceData(){new Thread(()->{try{JSONObject w=request("GET","/warehouses",token,null);warehouses=w.optJSONArray("warehouses");}catch(Exception ignored){}try{JSONObject s=request("GET","/store_orders",token,null);storeOrders=s.optJSONArray("store_orders");}catch(Exception ignored){}runOnUiThread(()->{refreshWarehouseSpinner(countWarehouse);refreshWarehouseSpinner(receiveWarehouse);refreshStoreOrderSpinner();});}).start();}
    private void refreshWarehouseSpinner(Spinner spinner){if(spinner==null)return;ArrayList<String> labels=new ArrayList<>();if(warehouses!=null)for(int i=0;i<warehouses.length();i++){JSONObject o=warehouses.optJSONObject(i);if(o!=null)labels.add(o.optString("warehouse_code","")+" - "+o.optString("warehouse_name","Warehouse"));}if(labels.isEmpty())labels.add("No assigned warehouses available");ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(a);}
    private Spinner warehouseSpinner(){Spinner s=new Spinner(this);refreshWarehouseSpinner(s);return s;}
    private Spinner storeOrderSpinner(){Spinner s=new Spinner(this);refreshStoreOrderSpinner(s);return s;}
    private void refreshStoreOrderSpinner(){refreshStoreOrderSpinner(receiveOrderSpinner);}
    private void refreshStoreOrderSpinner(Spinner spinner){if(spinner==null)return;ArrayList<String> labels=new ArrayList<>();if(storeOrders!=null)for(int i=0;i<storeOrders.length();i++){JSONObject o=storeOrders.optJSONObject(i);if(o!=null)labels.add(o.optString("order_number","SO #"+o.optInt("id")));}if(labels.isEmpty())labels.add("No approved Store Orders available");ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(a);}
    private int selectedWarehouse(Spinner s){if(s==null||warehouses==null||warehouses.length()==0)return 0;int p=s.getSelectedItemPosition();JSONObject o=warehouses.optJSONObject(p);return o==null?0:o.optInt("warehouse_id");}
    private void accumulate(ArrayList<JSONObject> list,JSONObject line,String quantityKey,String identityKey){int id=line.optInt(identityKey);for(int i=0;i<list.size();i++){JSONObject existing=list.get(i);if(existing.optInt(identityKey)==id){try{existing.put(quantityKey,existing.optDouble(quantityKey,0)+line.optDouble(quantityKey,0));}catch(Exception ignored){}return;}}list.add(line);}
    private JSONArray array(ArrayList<JSONObject> list){JSONArray a=new JSONArray();for(JSONObject o:list)a.put(o);return a;}
    private void updateBatch(String name,ArrayList<JSONObject> list){if(batchSummary==null)return;StringBuilder b=new StringBuilder(name+" lines: "+list.size()+"\n");for(JSONObject o:list)b.append("Item #").append(o.optInt("item_id")).append("  Qty: ").append(o.optString("counted_quantity",o.optString("quantity","—"))).append("\n");batchSummary.setText(b.toString());}

    private JSONObject request(String method,String path,String bearer,JSONObject body)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(API+path).openConnection();c.setRequestMethod(method);c.setConnectTimeout(20000);c.setReadTimeout(30000);c.setRequestProperty("Accept","application/json");if(bearer!=null)c.setRequestProperty("Authorization","Bearer "+bearer);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");try(OutputStream os=c.getOutputStream()){os.write(body.toString().getBytes(StandardCharsets.UTF_8));}}int code=c.getResponseCode();String ct=c.getContentType()==null?"unknown":c.getContentType();java.io.InputStream stream=(code>=200&&code<300)?c.getInputStream():c.getErrorStream();StringBuilder out=new StringBuilder();if(stream!=null)try(BufferedReader br=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){String line;while((line=br.readLine())!=null)out.append(line).append('\n');}c.disconnect();String raw=out.toString().trim();JSONObject json;try{json=new JSONObject(raw);}catch(JSONException e){String preview=raw.replaceAll("\\s+"," ");if(preview.length()>200)preview=preview.substring(0,200)+"…";throw new Exception("ERP returned non-JSON (HTTP "+code+", "+ct+"): "+(preview.isEmpty()?"empty response":preview));}if(code<200||code>=300)throw new Exception(json.optString("message","HTTP "+code));return json;}
    private void handleScan(Intent i){if(i==null)return;String a=i.getAction();if(SCAN_ACTION.equals(a)||"com.symbol.datawedge.data".equals(a)){String v=i.getStringExtra("com.symbol.datawedge.data_string");if(v==null)v=i.getStringExtra("barcode");if(v!=null&&!v.trim().isEmpty()&&barcode!=null){barcode.setText(v.trim());barcode.setSelection(barcode.length());if(token!=null){autoQueueLookup="lookup".equals(currentPage);lookup();}else setStatus("Barcode captured. Sign in to continue.");}}}

    private LinearLayout page(){scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(18),dp(16),dp(18),dp(24));l.setBackgroundColor(Color.rgb(247,248,249));scroll.addView(l,new ScrollView.LayoutParams(-1,-2));return l;}
    private void brand(LinearLayout l){text(l,"SHOPWISE",28,Color.rgb(167,25,32),true);text(l,"INVENTORY SCANNER  •  ZEBRA TC21",11,Color.DKGRAY,true);}
    private void navHeader(String name){brand(root);Button back=smallButton("‹  HOME");root.addView(back);back.setOnClickListener(v->buildHome());title(root,name);}
    private void title(LinearLayout l,String s){text(l,s,22,Color.rgb(35,39,42),true);}
    private void text(LinearLayout l,String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(7),0,dp(7));l.addView(t);}
    private EditText field(String hint,int type){EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(16);e.setHint(hint);e.setInputType(type);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(52));p.topMargin=dp(7);e.setLayoutParams(p);return e;}
    private TextView message(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.rgb(65,75,80));t.setTextSize(14);t.setPadding(dp(13),dp(13),dp(13),dp(13));t.setBackground(panel());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);t.setLayoutParams(p);return t;}
    private Button button(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setTextSize(13);b.setAllCaps(false);b.setTextColor(primary?Color.WHITE:Color.rgb(167,25,32));b.setBackgroundColor(primary?Color.rgb(167,25,32):Color.WHITE);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(50));p.topMargin=dp(9);b.setLayoutParams(p);return b;}
    private Button smallButton(String s){Button b=new Button(this);b.setText(s);b.setTextSize(11);b.setAllCaps(false);b.setTextColor(Color.rgb(167,25,32));return b;}
    private void featureButton(String name,String desc,Runnable action){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(14),dp(10),dp(14),dp(10));c.setBackground(panel());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);root.addView(c,p);text(c,name,14,Color.rgb(167,25,32),true);text(c,desc,12,Color.DKGRAY,false);c.setOnClickListener(v->action.run());}
    private GradientDrawable panel(){GradientDrawable d=new GradientDrawable();d.setColor(Color.WHITE);d.setCornerRadius(dp(12));d.setStroke(dp(1),Color.rgb(228,231,234));return d;}
    private void footer(LinearLayout l){text(l,"SHOPWISE GLOBAL LIMITED  •  erp.shopwise.ng",10,Color.GRAY,false);}
    private void show(){setContentView(scroll);}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private void setStatus(String s){runOnUiThread(()->{if(status!=null)status.setText(s);});}
    private String safe(String s){return s==null?"Unknown error":s;}
    private boolean number(String s){try{return Double.isFinite(Double.parseDouble(s));}catch(Exception e){return false;}}
}

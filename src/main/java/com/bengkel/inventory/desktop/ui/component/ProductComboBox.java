package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.dto.ProductDto;
import java.util.List;
import java.util.Optional;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.plaf.basic.BasicComboBoxEditor;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public final class ProductComboBox extends JComboBox<ProductDto> {

    private List<ProductDto> products = List.of();
    private final JTextField editorField = new JTextField();

    public ProductComboBox() {
        setEditable(true);
        setRenderer(new ProductItemRenderer());
        setEditor(new BasicComboBoxEditor() {
            {
                editor = editorField;
            }
            @Override public void setItem(Object item) {
                editorField.setText(item instanceof ProductDto dto ? ProductItemRenderer.displayText(dto)
                        : ProductItemRenderer.PLACEHOLDER);
                editorField.setForeground(item == null
                        ? com.bengkel.inventory.desktop.config.UiColors.TEXT_DISABLED
                        : com.bengkel.inventory.desktop.config.UiColors.TEXT_PRIMARY);
            }
            @Override public Object getItem() {
                ProductDto match = match(editorField.getText()).orElse(null);
                return match == null ? editorField.getText() : match;
            }
        });
        editorField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { repaint(); }
            @Override public void removeUpdate(DocumentEvent event) { repaint(); }
            @Override public void changedUpdate(DocumentEvent event) { repaint(); }
        });
        setSelectedItem(null);
        getAccessibleContext().setAccessibleName("Cari barang berdasarkan kode atau nama");
    }

    public void setProducts(List<ProductDto> products) {
        ProductDto selected = getSelectedProduct();
        String previousInput = editorField.getText();
        this.products = List.copyOf(products);
        setModel(new javax.swing.DefaultComboBoxModel<>(this.products.toArray(ProductDto[]::new)));
        if (selected != null) match(selected.kodeBarang()).ifPresent(this::setSelectedItem);
        if (selected == null) {
            setSelectedItem(null);
            if (!previousInput.isBlank() && !ProductItemRenderer.PLACEHOLDER.equals(previousInput)) {
                editorField.setText(previousInput);
            }
        }
    }

    public ProductDto getSelectedProduct() {
        Object selected = getSelectedItem();
        if (selected instanceof ProductDto dto && ProductItemRenderer.displayText(dto).equals(editorField.getText())) return dto;
        return match(editorField.getText()).orElse(null);
    }

    public Optional<ProductDto> match(String query) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isEmpty() || ProductItemRenderer.PLACEHOLDER.equals(normalized)) return Optional.empty();
        Optional<ProductDto> renderedOption = products.stream()
                .filter(product -> ProductItemRenderer.displayText(product).equalsIgnoreCase(normalized)).findFirst();
        if (renderedOption.isPresent()) return renderedOption;
        String exact = products.stream().filter(p -> p.kodeBarang().equalsIgnoreCase(normalized)
                || p.namaBarang().equalsIgnoreCase(normalized)).map(ProductDto::kodeBarang).findFirst().orElse(null);
        if (exact != null) return products.stream().filter(p -> p.kodeBarang().equals(exact)).findFirst();
        return products.stream().filter(p -> ProductItemRenderer.matches(p, normalized)).findFirst();
    }

}
